package uk.gov.hmcts.reform.lrdapi.service.impl;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParamV2;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;
import uk.gov.hmcts.reform.lrdapi.util.MappingUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ALPHA_NUMERIC_REGEX;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.MRD_VENUE_ID_REGEX;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkForInvalidIdentifiersAndRemoveFromIdList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkIfValidCsvIdentifiersAndReturnList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.isListContainsTextIgnoreCase;


@Slf4j
@Service
public class CourtVenueV2ServiceImpl implements CourtVenueV2Service {

    private final CourtVenueV2Repository courtVenueV2Repository;

    private final String loggingComponentName;

    @Autowired
    public CourtVenueV2ServiceImpl(CourtVenueV2Repository courtVenueV2Repository,
                                   @Value("${loggingComponentName}")
                                   String loggingComponentName) {
        this.courtVenueV2Repository = courtVenueV2Repository;
        this.loggingComponentName = loggingComponentName;
    }

    @Override
    public List<String> prepareEpimsIds(String epimsIds, String serviceCode) {

        if (StringUtils.isBlank(epimsIds)) {
            return Collections.emptyList();
        }

        boolean serviceCodePresent = StringUtils.isNotBlank(serviceCode);

        if (epimsIds.strip().equalsIgnoreCase(LocationRefConstants.ALL)) {
            if (serviceCodePresent) {
                throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED, epimsIds));
            }
            return Collections.emptyList();
        }

        List<String> ids = checkIfValidCsvIdentifiersAndReturnList(epimsIds, EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED);
        if (isListContainsTextIgnoreCase(ids, LocationRefConstants.ALL)) {
            if (serviceCodePresent) {
                throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED, epimsIds));
            }
            return Collections.emptyList();
        }

        checkForInvalidIdentifiersAndRemoveFromIdList(ids, ALPHA_NUMERIC_REGEX, log, loggingComponentName,
            EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED);

        return ids;
    }


    @Override
    public List<String> prepareMrdVenueIds(String mrdVenueIds) {
        if (StringUtils.isBlank(mrdVenueIds)) {
            return Collections.emptyList();
        }
        List<String> ids = checkIfValidCsvIdentifiersAndReturnList(mrdVenueIds,
                                                                   EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED);
        checkForInvalidIdentifiersAndRemoveFromIdList(ids, MRD_VENUE_ID_REGEX,
                                                      log, loggingComponentName,
                                                      EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED);
        return ids.stream().map(id -> id.toUpperCase(Locale.ROOT)).toList();
    }


    @Override
    public List<String> prepareTypeCodes(String typeCodesCsv, String exceptionMessage) {
        if (StringUtils.isBlank(typeCodesCsv)) {
            return Collections.emptyList();
        }
        List<String> codes = checkIfValidCsvIdentifiersAndReturnList(typeCodesCsv, exceptionMessage);
        checkForInvalidIdentifiersAndRemoveFromIdList(codes, ALPHA_NUMERIC_REGEX,
                                                      log, loggingComponentName,
                                                      exceptionMessage);
        return codes.stream().map(code -> code.toUpperCase(Locale.ROOT)).toList();
    }


    @Override
    public List<LrdCourtVenueV2Response> retrieveCourtVenueDetails(CourtVenueRequestParamV2 requestParams) {
        Specification<CourtVenueV2> specification = buildSpecification(requestParams);
        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findAll(specification);

        return courtVenues.stream()
            .map(MappingUtils::buildCourtVenueV2Response)
            .toList();
    }


    private Specification<CourtVenueV2> buildSpecification(CourtVenueRequestParamV2 requestParams) {
        return (root, query, criteriaBuilder) -> {
            query.distinct(true);
            root.fetch("region", JoinType.LEFT);
            root.fetch("cluster", JoinType.LEFT);
            root.fetch("courtStatusRef", JoinType.LEFT);
            root.fetch("names", JoinType.LEFT);
            root.fetch("addresses", JoinType.LEFT);
            root.fetch("contacts", JoinType.LEFT);
            root.fetch("uses", JoinType.LEFT);
            root.fetch("urls", JoinType.LEFT);
            root.fetch("referenceCodes", JoinType.LEFT);

            List<Predicate> predicates = new ArrayList<>();

            // primary filters
            if (!CollectionUtils.isEmpty(requestParams.getMrdVenueIds())) {
                predicates.add(criteriaBuilder.upper(root.get("mrdVenueId")).in(requestParams.getMrdVenueIds()));
            }
            if (!CollectionUtils.isEmpty(requestParams.getEpimsIds())) {
                predicates.add(root.get("epimsId").in(requestParams.getEpimsIds()));
            }
            if (StringUtils.isNotBlank(requestParams.getServiceCode())) {
                predicates.add(criteriaBuilder.equal(
                    criteriaBuilder.upper(root.get("serviceCode")),
                    requestParams.getServiceCode().strip().toUpperCase(Locale.ROOT)
                ));
            }
            if (requestParams.getRegionId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("regionId"), requestParams.getRegionId().toString()));
            }
            if (requestParams.getClusterId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("clusterId"), requestParams.getClusterId().toString()));
            }
            if (StringUtils.isNotBlank(requestParams.getBuildingLocationId())) {
                predicates.add(criteriaBuilder.equal(
                    criteriaBuilder.upper(root.get("mrdBuildingLocationId")),
                    requestParams.getBuildingLocationId().strip().toUpperCase(Locale.ROOT)
                ));
            }

            // secondary filters
            if (!CollectionUtils.isEmpty(requestParams.getUseMappingCodes())) {
                Subquery<Integer> useMappingSubquery = query.subquery(Integer.class);
                var useMapping = useMappingSubquery.from(CourtVenueUse.class);
                useMappingSubquery.select(criteriaBuilder.literal(1))
                    .where(
                        criteriaBuilder.equal(useMapping.get("mrdVenueId"), root.get("mrdVenueId")),
                        criteriaBuilder.upper(useMapping.get("useType")).in(requestParams.getUseMappingCodes())
                    );
                predicates.add(criteriaBuilder.exists(useMappingSubquery));
            }
            if (StringUtils.isNotBlank(requestParams.getLocationType())) {
                predicates.add(criteriaBuilder.equal(
                    criteriaBuilder.upper(root.get("locationType")),
                    requestParams.getLocationType().toUpperCase(Locale.ROOT)));
            }
            if (requestParams.isFilterOpenVenues()) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.upper(root.get("courtStatusCode")), "OPEN"));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

}
