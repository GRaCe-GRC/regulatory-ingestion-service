package io.github.gracegrc.regulatoryingestionservice.boot;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sns.SnsClient;

class AwsConfigTest {

	private final AwsConfig awsConfig = new AwsConfig();

	@Test
	void s3ClientWithAnEndpointUsesItWithPathStyleAddresses() {
		try (S3Client s3Client = awsConfig.s3Client("eu-west-1", "http://localstack.test:4566")) {
			assertThat(s3Client.serviceClientConfiguration().region()).isEqualTo(Region.EU_WEST_1);
			assertThat(s3Client.serviceClientConfiguration().endpointOverride())
				.contains(URI.create("http://localstack.test:4566"));
			assertThat(s3Client.utilities().getUrl(builder -> builder.bucket("bucket").key("key")))
				.hasToString("http://localstack.test:4566/bucket/key");
		}
	}

	@Test
	void s3ClientWithoutAnEndpointUsesTheAwsEndpoints() {
		try (S3Client s3Client = awsConfig.s3Client("eu-west-1", "")) {
			assertThat(s3Client.serviceClientConfiguration().endpointOverride()).isEmpty();
			assertThat(s3Client.utilities().getUrl(builder -> builder.bucket("bucket").key("key")))
				.hasToString("https://bucket.s3.eu-west-1.amazonaws.com/key");
		}
	}

	@Test
	void snsClientWithAnEndpointUsesIt() {
		try (SnsClient snsClient = awsConfig.snsClient("eu-west-1", "http://localstack.test:4566")) {
			assertThat(snsClient.serviceClientConfiguration().region()).isEqualTo(Region.EU_WEST_1);
			assertThat(snsClient.serviceClientConfiguration().endpointOverride())
				.contains(URI.create("http://localstack.test:4566"));
		}
	}

	@Test
	void snsClientWithoutAnEndpointUsesTheAwsEndpoints() {
		try (SnsClient snsClient = awsConfig.snsClient("eu-west-1", "")) {
			assertThat(snsClient.serviceClientConfiguration().region()).isEqualTo(Region.EU_WEST_1);
			assertThat(snsClient.serviceClientConfiguration().endpointOverride()).isEmpty();
		}
	}

}
