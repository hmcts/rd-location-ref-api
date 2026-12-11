package uk.gov.hmcts.reform.lrdapi.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;

public interface CourtVenueV2Repository extends JpaRepository<CourtVenueV2, String>,
    JpaSpecificationExecutor<CourtVenueV2> {

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.region LEFT JOIN FETCH cv.cluster "
        + "LEFT JOIN FETCH cv.courtStatusRef where cv.epimsId in (:epimmsIdList)")
    List<CourtVenueV2> findByEpimsIdIn(List<String> epimmsIdList);

    @Query("""
        select distinct cv from court_venue_v2 cv
        LEFT JOIN FETCH cv.region
        LEFT JOIN FETCH cv.cluster
        LEFT JOIN FETCH cv.courtStatusRef
        LEFT JOIN FETCH cv.names
        LEFT JOIN FETCH cv.addresses
        LEFT JOIN FETCH cv.contacts
        LEFT JOIN FETCH cv.uses
        LEFT JOIN FETCH cv.urls
        LEFT JOIN FETCH cv.referenceCodes
        where upper(cv.mrdVenueId) in (:mrdVenueIds)
        """)
    List<CourtVenueV2> findByMrdVenueIdInWithDetails(List<String> mrdVenueIds);

    @Query("""
        select distinct cv from court_venue_v2 cv
        LEFT JOIN FETCH cv.region
        LEFT JOIN FETCH cv.cluster
        LEFT JOIN FETCH cv.courtStatusRef
        LEFT JOIN FETCH cv.names
        LEFT JOIN FETCH cv.addresses
        LEFT JOIN FETCH cv.contacts
        LEFT JOIN FETCH cv.uses
        LEFT JOIN FETCH cv.urls
        LEFT JOIN FETCH cv.referenceCodes
        where upper(cv.serviceCode) = upper(:serviceCode)
        """)
    List<CourtVenueV2> findByServiceCode(String serviceCode);

}
