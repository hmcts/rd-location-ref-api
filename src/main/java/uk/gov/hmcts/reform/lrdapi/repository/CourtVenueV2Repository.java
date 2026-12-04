package uk.gov.hmcts.reform.lrdapi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;

import java.util.List;

public interface CourtVenueV2Repository extends JpaRepository<CourtVenueV2, String> {

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType"
        + " LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region "
        + "where cv.epimsId in (:epimmsIdList)")
    List<CourtVenueV2> findByEpimsIdIn(List<String> epimmsIdList);

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType"
        + " LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region "
        + "where upper(cv.mrdVenueId) = upper(:mrdVenueId)")
    List<CourtVenueV2> findByMrdVenueId(String mrdVenueId);

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType"
        + " LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region "
        + "where upper(cv.mrdBuildingLocationId) = upper(:buildingLocationId)")
    List<CourtVenueV2> findByMrdBuildingLocationId(String buildingLocationId);

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType"
        + " LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region "
        + "where upper(cv.mrdVenueId) in (:mrdVenueIds)")
    List<CourtVenueV2> findByMrdVenueIdIn(List<String> mrdVenueIds);

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType"
        + " LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region "
        + "where cv.courtTypeId = :courtTypeId")
    List<CourtVenueV2> findByCourtTypeId(String courtTypeId);

    @Query(value = """
             select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType
             LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region
             where (:serviceCode is null or upper(cv.serviceCode) = :serviceCode)
             and (:courtTypeId is null or cv.courtTypeId = :courtTypeId)
             and (:epimmsIdList is null or cv.epimsId in (:epimmsIdList))
             and (:courtTypeId is not null or :epimmsIdList is not null)
             """)
    List<CourtVenueV2> findByCourtTypeIdServiceCodeAndEpimsId(List<String> epimmsIdList,
                                                               String courtTypeId,
                                                               String serviceCode);

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType"
        + " LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region "
        + "where cv.regionId = :regionId")
    List<CourtVenueV2> findByRegionId(String regionId);

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType"
        + " LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region "
        + "where cv.clusterId = :clusterId")
    List<CourtVenueV2> findByClusterId(String clusterId);

    @Query(value = "select cv from court_venue_v2 cv "
        + "where upper(cv.courtName) = upper(:courtVenueName) "
        + "or upper(cv.siteName) = upper(:courtVenueName)")
    List<CourtVenueV2> findByCourtVenueNameOrSiteName(String courtVenueName);

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.courtType"
        + " LEFT JOIN FETCH cv.cluster LEFT JOIN FETCH cv.region ")
    List<CourtVenueV2> findAllCourtVenues();

    @Query("""
        select distinct cv from court_venue_v2 cv
        LEFT JOIN FETCH cv.courtType
        LEFT JOIN FETCH cv.cluster
        LEFT JOIN FETCH cv.region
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
        select distinct cv.mrdVenueId from court_venue_v2 cv
        join cv.uses useMapping
        where cv.mrdVenueId in (:mrdVenueIds)
        and upper(useMapping.useType) in (:useMappingCodes)
        """)
    List<String> findMrdVenueIdsByUseMappingCodes(List<String> mrdVenueIds, List<String> useMappingCodes);
}
