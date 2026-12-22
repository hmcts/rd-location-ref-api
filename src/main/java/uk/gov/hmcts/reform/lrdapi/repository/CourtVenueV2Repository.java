package uk.gov.hmcts.reform.lrdapi.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;

public interface CourtVenueV2Repository extends JpaRepository<CourtVenueV2, String>,
    JpaSpecificationExecutor<CourtVenueV2> {

    @Query(value = "select cv from court_venue_v2 cv LEFT JOIN FETCH cv.region LEFT JOIN FETCH cv.cluster "
        + "LEFT JOIN FETCH cv.courtStatusRef where cv.epimsId in (:epimmsIdList)")
    List<CourtVenueV2> findByEpimsIdIn(@Param("epimmsIdList") List<String> epimmsIdList);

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
    List<CourtVenueV2> findByMrdVenueIdInWithDetails(@Param("mrdVenueIds") List<String> mrdVenueIds);

    @Query(value = """
        select distinct cv.*
        from court_venue cv
        left join court_venue_name cvn on cvn.mrd_venue_id = cv.mrd_venue_id
        left join court_venue_address cva on cva.mrd_venue_id = cv.mrd_venue_id
        where upper(coalesce(cv.court_status_code, cv.court_status)) = 'OPEN'

          -- search string (default language = EN when no language codes supplied)
          and (
                (
                  upper(cvn.name) like upper(concat('%', :searchString, '%'))
                  and (:noNameTypes = true or upper(cvn.court_name_type) in (:nameTypes))
                  and upper(cvn.language_code) in (:languageCodes)
                )
                or
                (
                  (
                    upper(cva.address) like upper(concat('%', :searchString, '%'))
                    or upper(cva.post_code) like upper(concat('%', :searchString, '%'))
                  )
                  and (:noAddressTypes = true or upper(cva.address_type) in (:addressTypes))
                  and upper(cva.language_code) in (:languageCodes)
                )
              )

          -- optional: service codes (CSV/list)
          and (:noServiceCodes = true or upper(cv.service_code) in (:serviceCodes))

          -- optional: location type (single value)
          and (:locationType is null or upper(cv.location_type) = upper(:locationType))

          -- optional: use mapping codes (CSV/list of use_type codes, e.g. HEARING, CASE_MANAGEMENT, TEMPORARY)
          and (
                :noUseMappingCodes = true
                or exists (
                    select 1
                    from court_venue_use_mapping cvum
                    where cvum.mrd_venue_id = cv.mrd_venue_id
                      and upper(cvum.use_type) in (:useMappingCodes)
                )
              )
        """, nativeQuery = true)
    List<CourtVenueV2> findBySearchString(
        @Param("searchString") String searchString,
        @Param("nameTypes") List<String> nameTypes,
        @Param("noNameTypes") boolean noNameTypes,
        @Param("addressTypes") List<String> addressTypes,
        @Param("noAddressTypes") boolean noAddressTypes,
        @Param("languageCodes") List<String> languageCodes,
        @Param("serviceCodes") List<String> serviceCodes,
        @Param("noServiceCodes") boolean noServiceCodes,
        @Param("locationType") String locationType,
        @Param("useMappingCodes") List<String> useMappingCodes,
        @Param("noUseMappingCodes") boolean noUseMappingCodes
    );

 }


