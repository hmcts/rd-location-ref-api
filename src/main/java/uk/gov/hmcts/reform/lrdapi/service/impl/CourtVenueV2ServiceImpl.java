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
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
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
import java.util.Map;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ALPHA_NUMERIC_REGEX;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkForInvalidIdentifiersAndRemoveFromIdList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkIfValidCsvIdentifiersAndReturnList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.isListContainsTextIgnoreCase;

@Slf4j
@Service
public class CourtVenueV2ServiceImpl implements CourtVenueV2Service {

    private final CourtVenueV2Repository courtVenueV2Repository;

    @Value("${loggingComponentName}")
    private String loggingComponentName;

    @Autowired
    public CourtVenueV2ServiceImpl(CourtVenueV2Repository courtVenueV2Repository,
                                   @Value("${loggingComponentName}")
                                   String loggingComponentName) {
        this.courtVenueV2Repository = courtVenueV2Repository;
        this.loggingComponentName = loggingComponentName;
    }

    @Override
    public List<LrdCourtVenueV2Response> retrieveCourtVenuesBySearchStringV2(CourtVenueRequestParamV2 params) {
        List<String> languageCodes = params.getSearchLanguageCodes();
        if (languageCodes.isEmpty()) {
            languageCodes = List.of("EN"); // default when not supplied
        }

        List<String> nameTypes = params.getSearchNameTypes();
        List<String> addressTypes = params.getSearchAddressTypes();
        List<String> serviceCodeList = params.getServiceCodes();
        List<String> useMappingCodes = params.getUseMappingCodes();

        boolean noNameTypes = nameTypes.isEmpty();
        boolean noAddressTypes = addressTypes.isEmpty();
        boolean noServiceCodes = serviceCodeList.isEmpty();
        boolean noUseMappingCodes = useMappingCodes.isEmpty();

        // avoid empty-IN bind issues when a list means "no restriction"
        List<String> nameTypesParam = noNameTypes ? List.of("") : nameTypes;
        List<String> addressTypesParam = noAddressTypes ? List.of("") : addressTypes;
        List<String> serviceCodesParam = noServiceCodes ? List.of("") : serviceCodeList;
        List<String> useMappingCodesParam = noUseMappingCodes ? List.of("") : useMappingCodes;

        String locationTypeParam = StringUtils.stripToNull(params.getLocationType());

        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findBySearchString(
            params.getSearchString().toUpperCase(Locale.ROOT),
            nameTypesParam,
            noNameTypes,
            addressTypesParam,
            noAddressTypes,
            languageCodes,
            serviceCodesParam,
            noServiceCodes,
            locationTypeParam,
            useMappingCodesParam,
            noUseMappingCodes
        );

        if (courtVenues.isEmpty()) {
            String message = "No court venues found for search criteria: " + params.getSearchString();
            log.error("{} : {}", loggingComponentName, message);
            throw new ResourceNotFoundException(message);
        }

        return buildResponses(courtVenues);
    }


    private List<LrdCourtVenueV2Response> buildResponses(List<CourtVenueV2> courtVenues) {
        List<String> venueIdsToLoadDetails = courtVenues.stream()
            .map(CourtVenueV2::getMrdVenueId)
            .filter(StringUtils::isNotBlank)
            .map(String::toUpperCase)
            .distinct()
            .toList();

        CourtVenueRequestParamV2 detailRequest = CourtVenueRequestParamV2.builder()
            .mrdVenueIds(venueIdsToLoadDetails)
            .build();

        Map<String, CourtVenueV2> venuesWithDetailsByMrdVenueId = venueIdsToLoadDetails.isEmpty() ? Map.of()
            : courtVenueV2Repository.findAll(buildSpecification(detailRequest)).stream()
                .collect(Collectors.toMap(cv -> cv.getMrdVenueId().toUpperCase(), cv -> cv, (a, b) -> a));

        Map<String, String> parentVenueIdsByEpimmsId = getParentVenueIdsByEpimmsId(courtVenues);

        return courtVenues.stream()
            .filter(cv -> StringUtils.isNotBlank(cv.getMrdVenueId()))
            .map(cv -> venuesWithDetailsByMrdVenueId.getOrDefault(cv.getMrdVenueId().toUpperCase(), cv))
            .map(courtVenue -> MappingUtils.buildCourtVenueV2Response(courtVenue)
                .toBuilder()
                .parentVenueId(parentVenueIdsByEpimmsId.get(
                    StringUtils.upperCase(courtVenue.getParentLocation())
                ))
                .build())
            .toList();
    }

    private Map<String, String> getParentVenueIdsByEpimmsId(List<CourtVenueV2> courtVenues) {
        List<String> parentEpimmsIds = courtVenues.stream()
            .map(CourtVenueV2::getParentLocation)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .toList();
        if (parentEpimmsIds.isEmpty()) {
            return Map.of();
        }
        return courtVenueV2Repository.findByEpimsIdIn(parentEpimmsIds)
            .stream()
            .filter(cv -> StringUtils.isNotBlank(cv.getEpimsId()) && StringUtils.isNotBlank(cv.getMrdVenueId()))
            .collect(Collectors.toMap(cv -> cv.getEpimsId().toUpperCase(), CourtVenueV2::getMrdVenueId, (a, b) -> a));
    }

    /**
     * Fetches the complete venue graph for a set of matched venues. The search query remains
     * responsible for partial name/address matching; this specification is used for detail loading.
     */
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
                    requestParams.getLocationType().strip().toUpperCase(Locale.ROOT)
                ));
            }
            if (requestParams.isFilterOpenVenues()) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.upper(root.get("courtStatusCode")), "OPEN"));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }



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
    public List<String> prepareAddressTypes(String searchAddressTypes, String exceptionMessage) {
        if (StringUtils.isBlank(searchAddressTypes)) {
            return Collections.emptyList();
        }
        List<String> codes = checkIfValidCsvIdentifiersAndReturnList(searchAddressTypes, exceptionMessage);
        checkForInvalidIdentifiersAndRemoveFromIdList(codes, ALPHA_NUMERIC_REGEX,
                                                      log, loggingComponentName,
                                                      exceptionMessage);
        return codes.stream().map(code -> code.toUpperCase(Locale.ROOT)).toList();
    }

    @Override
    public List<String> prepareNameTypes(String searchNameTypes, String exceptionMessage) {
        if (StringUtils.isBlank(searchNameTypes)) {
            return Collections.emptyList();
        }
        List<String> codes = checkIfValidCsvIdentifiersAndReturnList(searchNameTypes, exceptionMessage);
        checkForInvalidIdentifiersAndRemoveFromIdList(codes, ALPHA_NUMERIC_REGEX,
                                                      log, loggingComponentName,
                                                      exceptionMessage);
        return codes.stream().map(code -> code.toUpperCase(Locale.ROOT)).toList();
    }

    @Override
    public List<String> prepareLanguageCodes(String searchLanguageCodes, String exceptionMessage) {
        if (StringUtils.isBlank(searchLanguageCodes)) {
            return Collections.emptyList();
        }
        List<String> codes = checkIfValidCsvIdentifiersAndReturnList(searchLanguageCodes, exceptionMessage);
        checkForInvalidIdentifiersAndRemoveFromIdList(codes, ALPHA_NUMERIC_REGEX,
                                                      log, loggingComponentName,
                                                      exceptionMessage);
        return codes.stream().map(code -> code.toUpperCase(Locale.ROOT)).toList();
    }


    @Override
    public List<String> prepareServiceCodes(String serviceCodes, String exceptionMessage) {
        if (StringUtils.isBlank(serviceCodes)) {
            return Collections.emptyList();
        }
        List<String> codes = checkIfValidCsvIdentifiersAndReturnList(serviceCodes, exceptionMessage);
        checkForInvalidIdentifiersAndRemoveFromIdList(
            codes, ALPHA_NUMERIC_REGEX,
                log, loggingComponentName,
            exceptionMessage
            );

        return codes.stream().map(code -> code.toUpperCase(Locale.ROOT)).toList();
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


}

