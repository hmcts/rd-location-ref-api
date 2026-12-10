package uk.gov.hmcts.reform.lrdapi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;


public interface CourtVenueV2Repository extends JpaRepository<CourtVenueV2, String> {
}
