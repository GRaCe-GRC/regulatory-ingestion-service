package io.github.gracegrc.regulatoryingestionservice.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.RegulatoryRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.domain.model.dto.ReviewStatus;
import io.github.gracegrc.regulatoryingestionservice.domain.model.exception.UnknownReviewStatusException;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiRequirementRequestDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiRequirementResponseDto;
import io.github.gracegrc.regulatoryingestionservice.service.model.dto.RegulatoryApiReviewStatus;
import io.github.gracegrc.regulatoryingestionservice.service.regulatory.RegulatoryApiService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegulatoryRequirementServiceImplTest {

	private static final UUID ID = UUID.fromString("e1f2a3b4-c5d6-4e7f-8a9b-0c1d2e3f4a50");

	private static final UUID FILE_ID = UUID.fromString("c4d5e6f7-1a2b-4c3d-8e9f-0a1b2c3d4e50");

	private static final UUID PARENT_ID = UUID.fromString("a9b8c7d6-e5f4-4a3b-9c2d-1e0f9a8b7c60");

	private static final Instant CREATED_AT = Instant.parse("2026-10-01T10:15:30Z");

	private static final RegulatoryApiRequirementResponseDto API_REQUIREMENT = new RegulatoryApiRequirementResponseDto(
			ID, FILE_ID, PARENT_ID, "164.308(a)(4)(i)", "Isolating health care clearinghouse functions", "Text",
			RegulatoryApiReviewStatus.PENDING, null, null, null, CREATED_AT, "admin-console");

	private static final RegulatoryRequirementResponseDto REQUIREMENT = new RegulatoryRequirementResponseDto(ID,
			FILE_ID, PARENT_ID, "164.308(a)(4)(i)", "Isolating health care clearinghouse functions", "Text",
			ReviewStatus.PENDING, null, null, null, CREATED_AT, "admin-console");

	@Mock
	private RegulatoryApiService regulatoryApiService;

	@InjectMocks
	private RegulatoryRequirementServiceImpl regulatoryRequirementService;

	@Test
	void createSendsTheMappedRequestWithTheCreatorAndReturnsTheId() {
		given(regulatoryApiService.createRequirement(new RegulatoryApiRequirementRequestDto(FILE_ID, PARENT_ID,
				"164.308(a)(4)(i)", "Isolating health care clearinghouse functions", "Text",
				RegulatoryApiReviewStatus.PENDING, "admin-console")))
			.willReturn(ID);

		assertThat(regulatoryRequirementService.create(new RegulatoryRequirementRequestDto(FILE_ID, PARENT_ID,
				"164.308(a)(4)(i)", "Isolating health care clearinghouse functions", "Text", ReviewStatus.PENDING,
				"admin-console")))
			.isEqualTo(ID);
	}

	@Test
	void findAllPassesEveryFilterAndMapsTheList() {
		given(regulatoryApiService.findAllRequirements(FILE_ID, PARENT_ID, RegulatoryApiReviewStatus.PENDING))
			.willReturn(List.of(API_REQUIREMENT));

		assertThat(regulatoryRequirementService.findAll(FILE_ID, PARENT_ID, ReviewStatus.PENDING)).containsExactly(REQUIREMENT);
	}

	@Test
	void findByIdMapsTheRequirementFromTheRegulatoryApi() {
		given(regulatoryApiService.findRequirementById(ID)).willReturn(API_REQUIREMENT);

		assertThat(regulatoryRequirementService.findById(ID)).isEqualTo(REQUIREMENT);
	}

	@Test
	void createWithAnUnknownStatusThrowsWithoutCallingTheRegulatoryApi() {
		assertThatThrownBy(() -> regulatoryRequirementService.create(
				new RegulatoryRequirementRequestDto(FILE_ID, null, "1", null, null, ReviewStatus.UNKNOWN, "admin-console")))
			.isInstanceOfSatisfying(UnknownReviewStatusException.class,
					ex -> assertThat(ex.getField()).isEqualTo("status"));
		then(regulatoryApiService).shouldHaveNoInteractions();
	}

	@Test
	void findAllWithAnUnknownStatusThrowsWithoutCallingTheRegulatoryApi() {
		assertThatThrownBy(() -> regulatoryRequirementService.findAll(FILE_ID, null, ReviewStatus.UNKNOWN))
			.isInstanceOf(UnknownReviewStatusException.class);
		then(regulatoryApiService).shouldHaveNoInteractions();
	}

	@Test
	void deleteAsksTheRegulatoryApiToDeleteIt() {
		regulatoryRequirementService.delete(ID);

		then(regulatoryApiService).should().deleteRequirement(ID);
	}

}
