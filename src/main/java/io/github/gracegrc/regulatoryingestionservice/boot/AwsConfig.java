package io.github.gracegrc.regulatoryingestionservice.boot;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.SnsClientBuilder;

@Configuration
public class AwsConfig {

	@Bean
	public S3Client s3Client(@Value("${aws.region}") String region, @Value("${aws.endpoint-url}") String endpointUrl) {
		S3ClientBuilder builder = S3Client.builder()
			.region(Region.of(region))
			.httpClientBuilder(UrlConnectionHttpClient.builder());
		if (StringUtils.hasText(endpointUrl)) {
			builder.endpointOverride(URI.create(endpointUrl)).forcePathStyle(true);
		}
		return builder.build();
	}

	@Bean
	public SnsClient snsClient(@Value("${aws.region}") String region,
			@Value("${aws.endpoint-url}") String endpointUrl) {
		SnsClientBuilder builder = SnsClient.builder()
			.region(Region.of(region))
			.httpClientBuilder(UrlConnectionHttpClient.builder());
		if (StringUtils.hasText(endpointUrl)) {
			builder.endpointOverride(URI.create(endpointUrl));
		}
		return builder.build();
	}

}
