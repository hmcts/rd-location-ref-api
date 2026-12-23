package uk.gov.hmcts.reform.lrdapi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;

public interface CourtVenueV2Repository extends JpaRepository<CourtVenueV2, String>,
    JpaSpecificationExecutor<CourtVenueV2> {
}
