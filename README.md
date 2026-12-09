# regulatory-ingestion-service

Acquires regulatory files, stores them and publishes RegulationIngested.

> **Status:** creates, reads and deletes regulatory authorities, frameworks, files and requirements through the [Regulatory API](https://github.com/GRaCe-GRC/regulatory-api), and stores a file's original PDF in Amazon S3.

## Stack
- Java (latest LTS at setup), Spring Boot (latest stable at setup)
- Maven, via the Maven wrapper (`./mvnw`)

## Getting started
The service calls the Regulatory API. To run both on one machine, start the Regulatory API on
port 8080 (see its README), then this service on another port:

```bash
SERVER_PORT=8081 ./mvnw spring-boot:run
```

| Environment variable | Default | Description |
|---|---|---|
| `REGULATORY_API_URL` | `http://localhost:8080` | Base URL of the Regulatory API |
| `AWS_REGION` | `us-east-1` | AWS region of the S3 client |
| `AWS_ENDPOINT_URL` | (empty: the AWS endpoints) | Endpoint override, e.g. `http://localhost:4566` for LocalStack; S3 then uses path-style addresses |
| `REGULATORY_FILES_BUCKET` | `grace-grc-regulatory-files` | Bucket for the originals |
| `INGESTION_MAX_FILE_SIZE` | `50MB` | Largest accepted file |
| `INGESTION_MAX_REQUEST_SIZE` | `51MB` | Largest multipart request (the file plus the other parts) |

AWS credentials come from the AWS SDK's default provider chain (for example `AWS_ACCESS_KEY_ID` and
`AWS_SECRET_ACCESS_KEY`, `test`/`test` for LocalStack, or an IAM role in AWS); none are configured
in this repository. To run against the sandbox (GRaCe-GRC-sandbox, LocalStack on port 4566):

```bash
SERVER_PORT=8081 REGULATORY_API_URL=http://localhost:8080 AWS_ENDPOINT_URL=http://localhost:4566 \
  AWS_ACCESS_KEY_ID=test AWS_SECRET_ACCESS_KEY=test ./mvnw spring-boot:run
```

| Endpoint | Description |
|---|---|
| `GET http://localhost:8080/actuator/health` | Health status (`UP`) |
| `GET http://localhost:8080/actuator/info` | Application info |
| `GET http://localhost:8080/swagger-ui.html` | API documentation (OpenAPI at `/v3/api-docs`) |

## Authorities API

| Method and path | Body | Response |
|---|---|---|
| `POST /api/v1/authorities` | `name`, `jurisdiction`, `createdBy` | `201`, empty body, `Location` header with the new authority's URL |
| `GET /api/v1/authorities` | | `200` with the list of authorities |
| `GET /api/v1/authorities/{id}` | | `200` with the authority |
| `DELETE /api/v1/authorities/{id}` | | `204`, empty body |

## Frameworks API

| Method and path | Body | Response |
|---|---|---|
| `POST /api/v1/frameworks` | `authorityId`, `name`, `shortName`, `citation`, `createdBy` | `201`, empty body, `Location` header with the new framework's URL |
| `GET /api/v1/frameworks?authorityId=` | | `200` with the list of frameworks, all of them or only the authority's |
| `GET /api/v1/frameworks/{id}` | | `200` with the framework |
| `DELETE /api/v1/frameworks/{id}` | | `204`, empty body |

## Files API

| Method and path | Body | Response |
|---|---|---|
| `POST /api/v1/files` | `frameworkId`, `title`, `sourceUrl`, `versionLabel`, `publicationDate`, `createdBy` | `201`, empty body, `Location` header with the new file's URL |
| `GET /api/v1/files?frameworkId=` | | `200` with the list of files, all of them or only the framework's |
| `GET /api/v1/files/{id}` | | `200` with the file |
| `DELETE /api/v1/files/{id}` | | `204`, empty body; also deletes the file's original in S3 |
| `POST /api/v1/files/{id}/content` | `multipart/form-data`: `file` (the PDF), `storedBy` | `201`, empty body, `Location` header with the content's URL; `204` when the same content is already stored |
| `GET /api/v1/files/{id}/content` | | `200` with the PDF |

`publicationDate` is a date (`YYYY-MM-DD`). A file also has its original's storage fields
`ingestionStatus` (`AWAITING_CONTENT`, `STORED`, `INGESTED`), `objectKey`, `contentType`,
`sizeBytes`, `sha256`, `originalFileName`, `acquisitionMethod`, `storedAt`, `storedBy` and
`ingestedAt` (`null` until set).
A status the Regulatory API adds later and this service does not know yet is returned as `UNKNOWN`
instead of failing the call.

### A file's original
`POST /api/v1/files/{id}/content` accepts PDF files only, up to 50 MB: the part's content type must
be `application/pdf` and its bytes must start with `%PDF-`. The service computes the SHA-256 while
reading the part (Spring buffers it to disk), reads the file from the Regulatory API, and then:

- **No content yet:** stores the object `files/{id}/{sha256}.pdf` in S3 (`Content-Type` and the
  SHA-256 checksum, which S3 verifies) and records the metadata with the Regulatory API's
  `PUT /api/v1/files/{id}/content` (`acquisitionMethod = UPLOAD`); the file becomes `STORED`. `201`.
- **The same SHA-256 is already stored:** nothing is written. `204`.
- **Another SHA-256 is already stored:** `409`. A new version of a regulation is a new file.

If the Regulatory API rejects the metadata (`4xx`, for example `409` when a concurrent upload of
other content won), the object just written is deleted and the Regulatory API's response is returned
unchanged. `GET /api/v1/files/{id}/content` streams the object back with `Content-Type`,
`Content-Length`, `ETag` (the SHA-256) and `Content-Disposition: attachment` with the original file
name. `DELETE /api/v1/files/{id}` deletes the row first, through the Regulatory API (which refuses
while the file has requirements), and then the object; when the object cannot be deleted the
response is still `204` and the key is logged.

```bash
curl -i -F "file=@regulation.pdf;type=application/pdf" -F "storedBy=me" \
  http://localhost:8081/api/v1/files/{id}/content
curl -o regulation.pdf http://localhost:8081/api/v1/files/{id}/content
```

## Requirements API

| Method and path | Body | Response |
|---|---|---|
| `POST /api/v1/requirements` | `fileId`, `parentRequirementId`, `provisionRef`, `heading`, `text`, `createdBy` | `201`, empty body, `Location` header with the new requirement's URL |
| `GET /api/v1/requirements?fileId=&parentId=` | | `200` with the list of requirements; each filter is optional |
| `GET /api/v1/requirements/{id}` | | `200` with the requirement |
| `DELETE /api/v1/requirements/{id}` | | `204`, empty body |

`parentRequirementId` is optional and must be a requirement of the same file.

## Errors
Requests are validated here (`400` with an `errors` field per property) and then sent to the
Regulatory API. Its `4xx` problem details are returned unchanged, for example `404` for an unknown
id, `409` for a duplicate name or `provisionRef`, and `409` when deleting an authority that still
has frameworks, a framework that still has files, a file that still has requirements or a
requirement that still has child requirements. When the Regulatory API fails, cannot be reached or
returns no `Location` for a new resource, the response is `502`. Calls to the Regulatory API are in
`boot/client/RegulatoryApiClient`, which uses the Regulatory API's own DTOs (`service/model/dto`);
the mappers in `domain/mapper` convert them to and from this service's DTOs.

Uploads add these problem details:

| Status | When | Detail |
|---|---|---|
| `400` | No `file` part, an empty file, or no `storedBy` | `errors` map per field |
| `404` | Unknown file (the Regulatory API's `404`); on `GET .../content`, a file without content | `File {id} has no content.` |
| `409` | The file already has other content | `File {id} already has content. Create a new file for a new version.` |
| `413` | The file is larger than `INGESTION_MAX_FILE_SIZE` | `The file is larger than 50 MB.` |
| `415` | The part is not `application/pdf` or does not start with `%PDF-` | `Only PDF files are accepted.` |
| `502` | S3 fails or cannot be reached | `S3 failed: <reason>` |

S3 is called from `boot/client/S3RegulatoryFilesStorageClient` with the AWS SDK for Java v2; the
client is built in `boot/AwsConfig`. `service/storage/S3RegulatoryFilesStorageService` wraps it for the
service layer, and `service/regulatory/RegulatoryFileContentService` uses that service.

## Test and build
```bash
./mvnw verify
```

Branch verify runs the same command on every push to a branch and on every pull request, through the
shared [Maven CI workflow](https://github.com/GRaCe-GRC/.github/blob/main/.github/workflows/maven-ci.yml) (`.github/workflows/branch-verify.yml`).

## Versions and images
Versions follow semantic versioning and come from the commit messages. Every merge to `main`
runs `.github/workflows/release.yml`: the CI again, then the shared
[release workflow](https://github.com/GRaCe-GRC/.github/blob/main/.github/workflows/README.md#release):

| Commit | Release |
|---|---|
| `fix: GRC-<n>: ...` | Patch |
| `feat: GRC-<n>: ...` | Minor |
| `chore:`, `docs:`, ... | No release |

A release creates the `vX.Y.Z` tag, a GitHub Release with notes, and the image
`ghcr.io/grace-grc/regulatory-ingestion-service:<version>` (also tagged `latest`). The version is not stored in
`pom.xml`: it uses `${revision}`, which is `0.0.1-SNAPSHOT` for local builds and the release
version in CI.

```bash
docker pull ghcr.io/grace-grc/regulatory-ingestion-service:latest
```

## Architecture
This repository is part of the **service layer**. It talks to the system of records only through the
inner APIs, and to other services through events (Amazon SQS/SNS).
See the [GRaCe-GRC documentation hub](https://github.com/GRaCe-GRC/GRaCe-GRC-docs).

## Contributing
See the organization's [contributing guide](https://github.com/GRaCe-GRC/.github/blob/main/CONTRIBUTING.md).
Commit messages use Conventional Commits with the ticket ID, for example
`feat: GRC-9: add <change>`.

## License
Licensed under the [Apache License 2.0](LICENSE).
