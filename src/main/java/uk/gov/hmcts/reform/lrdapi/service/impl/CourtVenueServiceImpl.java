package uk.gov.hmcts.reform.lrdapi.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
import uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueResponse;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenuesByServiceCodeResponse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenue;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueAddress;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueContact;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueName;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParam;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueRepository;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.BooleanUtils.isFalse;
import static org.apache.commons.lang3.ObjectUtils.isEmpty;
import static org.apache.commons.lang3.ObjectUtils.isNotEmpty;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.logging.log4j.util.Strings.isBlank;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ALPHA_NUMERIC_REGEX;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ALPHA_NUMERIC_REGEX_WITHOUT_UNDERSCORE;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.COMMA;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.COURT_STATUS_CLOSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.COURT_STATUS_OPEN;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_SERVICE_CODE_SPCL_CHAR;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.IS_CASE_MANAGEMENT_LOCATION_N;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.IS_CASE_MANAGEMENT_LOCATION_Y;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.IS_HEARING_LOCATION_N;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.IS_HEARING_LOCATION_Y;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.IS_TEMPORARY_LOCATION_N;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.IS_TEMPORARY_LOCATION_Y;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.MRD_VENUE_ID_REGEX;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_CLUSTER_ID;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_COURT_TYPE_ID;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_COURT_VENUE_NAME;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_MRD_VENUE_ID;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_REGION_ID;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_SERVICE_CODE;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkForInvalidIdentifiersAndRemoveFromIdList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkIfValidCsvIdentifiersAndReturnList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.isListContainsTextIgnoreCase;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.isRegexSatisfied;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.trimCourtVenueRequestParam;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.validateCourtVenueFilters;

@Slf4j
@Service
public class CourtVenueServiceImpl implements CourtVenueService {

    private static final String USE_HEARING = "HEARING";
    private static final String USE_CASE_MANAGEMENT = "CASE_MANAGEMENT";
    private static final String USE_DISTRICT_REGISTRY = "DISTRICT_REGISTRY";
    private static final String USE_TEMPORARY = "TEMPORARY";
    private static final String USE_NIGHTINGALE = "NIGHTINGALE";
    private static final String USE_APPEAL_CENTRE = "APPEAL_CENTRE";
    private static final String URL_TYPE_SERVICE = "SERVICE";
    private static final String URL_TYPE_FACT = "FACT";
    private static final String REFERENCE_CODE_VENUE_OU_CODE = "VENUE_OU_CODE";
    private static final String VALUE_Y = "Y";
    private static final String VALUE_N = "N";

    @Autowired
    CourtVenueRepository courtVenueRepository;

    @Autowired
    CourtVenueV2Repository courtVenueV2Repository;

    @Value("${loggingComponentName}")
    private String loggingComponentName;

    public static String validateServiceCode(String serviceCode) {
        String trimmedServiceCode = StringUtils.strip(serviceCode);

        if (isBlank(trimmedServiceCode)) {
            throw new InvalidRequestException("No service code provided");
        }
        if (isFalse(isRegexSatisfied(trimmedServiceCode, ALPHA_NUMERIC_REGEX_WITHOUT_UNDERSCORE))) {
            throw new InvalidRequestException(EXCEPTION_MSG_SERVICE_CODE_SPCL_CHAR);
        }
        return trimmedServiceCode;
    }

    @Override
    public LrdCourtVenuesByServiceCodeResponse retrieveCourtVenuesByServiceCode(String serviceCode) {

        String trimmedServiceCode = validateServiceCode(serviceCode);

        String serviceCodeIgnoreCase = trimmedServiceCode.toUpperCase();

        log.info("{} : Obtaining court venues for service code: {}", loggingComponentName, trimmedServiceCode);

        List<CourtVenue> courtVenues = courtVenueRepository.findByServiceCode(serviceCodeIgnoreCase);

        handleIfCourtVenuesEmpty(
            () -> isEmpty(courtVenues),
            "No court venues found for the given service code " + trimmedServiceCode,
            trimmedServiceCode
        );

        List<LrdCourtVenueResponse> courtVenueResponses = getCourtVenueListResponse(courtVenues);

        return new LrdCourtVenuesByServiceCodeResponse(courtVenues.get(0).getCourtType(),
                                                       courtVenueResponses, serviceCodeIgnoreCase);

    }

    @Override
    public List<LrdCourtVenueResponse> retrieveCourtVenuesBySearchString(String searchString, String courtTypeId,
                                                                         String serviceCodes,
                                                                         CourtVenueRequestParam requestParam) {
        log.info("{} : Obtaining court venue for search String: searchString: {}, courtTypeId: {}, "
                     + "serviceCodes: {}, isHearingLocation: {}, isCaseManagementLocation: {}, locationType: {}, "
                     + "isTemporaryLocation: {} ",
                 loggingComponentName, searchString, courtTypeId, serviceCodes, requestParam.getIsHearingLocation(),
                 requestParam.getIsCaseManagementLocation(),
                 requestParam.getLocationType(), requestParam.getIsTemporaryLocation());

        var result =  trimCourtVenueRequestParam(requestParam);
        validateCourtVenueFilters(result);

        List<String> courtTypeIdList = StringUtils.isEmpty(courtTypeId) ? null :
            Arrays.stream(courtTypeId.split(COMMA)).map(String::strip).toList();

        List<String> serviceCodeList = StringUtils.isEmpty(serviceCodes) ? null :
            Arrays.stream(serviceCodes.split(COMMA)).map(String::strip).toList();

        String isCaseManagementLocation = (StringUtils.isNotEmpty(result.getIsCaseManagementLocation()))
            ? result.getIsCaseManagementLocation().toUpperCase()
            : result.getIsCaseManagementLocation();

        String isHearingLocation = (StringUtils.isNotEmpty(result.getIsHearingLocation()))
            ? result.getIsHearingLocation().toUpperCase()
            : result.getIsHearingLocation();

        String locationType = (StringUtils.isNotEmpty(result.getLocationType()))
            ? result.getLocationType().toUpperCase()
            : result.getLocationType();

        String isTemporaryLocation = (StringUtils.isNotEmpty(result.getIsTemporaryLocation()))
            ? result.getIsTemporaryLocation().toUpperCase()
            : result.getIsTemporaryLocation();

        List<CourtVenue> courtVenues = courtVenueRepository.findBySearchStringAndCourtTypeId(
            searchString.toUpperCase(),
            courtTypeIdList,
            serviceCodeList,
            isCaseManagementLocation,
            isHearingLocation,
            locationType,
            isTemporaryLocation
        );

        return   getCourtVenueListResponse(courtVenues);
    }

    @Override
    public List<LrdCourtVenueResponse> retrieveCourtVenueDetails(String epimmsIds, Integer courtTypeId,
                                                                 String serviceCode, Integer regionId,
                                                                 Integer clusterId, String courtVenueName,
                                                                 boolean epimmsIdWithCourtTypeOrServiceCodePresent,
                                                                 CourtVenueRequestParam courtVenueRequestParam) {


        if (epimmsIdWithCourtTypeOrServiceCodePresent) {
            return getLrdCourtVenueResponses(
                retrieveCourtVenuesByEpimmsIdAndCourtType(epimmsIds, courtTypeId, serviceCode),
                courtVenueRequestParam
            );

        }
        if (isNotBlank(epimmsIds)) {
            return getLrdCourtVenueResponses(
                retrieveCourtVenuesByEpimmsId(epimmsIds),
                courtVenueRequestParam
            );

        }
        if (isNotEmpty(serviceCode)) {
            log.info("{} : Obtaining court venues for service codes: {}", loggingComponentName, serviceCode);

            List<LrdCourtVenueResponse> lrdCourtVenueResponse =
                getAllCourtVenues(
                    () -> courtVenueRepository.findByServiceCodeWithOpenCourtStatus(serviceCode), serviceCode,
                    NO_COURT_VENUES_FOUND_FOR_SERVICE_CODE
                );
            return getLrdCourtVenueResponses(lrdCourtVenueResponse, courtVenueRequestParam);
        }
        if (isNotEmpty(courtTypeId)) {
            log.info("{} : Obtaining court venues for court type id: {}", loggingComponentName, courtTypeId);

            List<LrdCourtVenueResponse> lrdCourtVenueResponse =
                getAllCourtVenues(
                    () -> courtVenueRepository.findByCourtTypeIdWithOpenCourtStatus(courtTypeId.toString()),
                    courtTypeId.toString(),
                    NO_COURT_VENUES_FOUND_FOR_COURT_TYPE_ID
                );
            return getLrdCourtVenueResponses(lrdCourtVenueResponse, courtVenueRequestParam);
        }
        if (isNotEmpty(regionId)) {
            log.info("{} : Obtaining court venues for region id: {}", loggingComponentName, regionId);
            List<LrdCourtVenueResponse> lrdCourtVenueResponse = getAllCourtVenues(
                () -> courtVenueRepository.findByRegionIdWithOpenCourtStatus(regionId.toString()),
                regionId.toString(),
                NO_COURT_VENUES_FOUND_FOR_REGION_ID
            );
            return getLrdCourtVenueResponses(lrdCourtVenueResponse, courtVenueRequestParam);

        }
        if (isNotEmpty(clusterId)) {
            log.info("{} : Obtaining court venues for cluster id: {}", loggingComponentName, clusterId);
            List<LrdCourtVenueResponse> lrdCourtVenueResponse = getAllCourtVenues(
                () -> courtVenueRepository.findByClusterIdWithOpenCourtStatus(clusterId.toString()),
                clusterId.toString(),
                NO_COURT_VENUES_FOUND_FOR_CLUSTER_ID
            );
            return getLrdCourtVenueResponses(lrdCourtVenueResponse, courtVenueRequestParam);
        }
        if (isNotEmpty(courtVenueName)) {
            log.info("{} : Obtaining court venues for court venue name: {}", loggingComponentName, courtVenueName);
            List<LrdCourtVenueResponse> lrdCourtVenueResponse = getAllCourtVenues(
                () -> courtVenueRepository.findByCourtVenueNameOrSiteName(courtVenueName.strip()),
                courtVenueName,
                NO_COURT_VENUES_FOUND_FOR_COURT_VENUE_NAME
            );
            return getLrdCourtVenueResponses(lrdCourtVenueResponse, courtVenueRequestParam);
        }
        List<LrdCourtVenueResponse> initialResult =
            getAllCourtVenues(() -> courtVenueRepository.findAllWithOpenCourtStatus(), null,
                              NO_COURT_VENUES_FOUND
            );
        return getLrdCourtVenueResponses(initialResult, courtVenueRequestParam);
    }



    private List<LrdCourtVenueResponse> retrieveCourtVenuesByEpimmsId(String epimmsId) {
        log.info("{} : Obtaining court venue for epimms id(s): {}", loggingComponentName, epimmsId);

        if (epimmsId.strip().equalsIgnoreCase(LocationRefConstants.ALL)) {
            return getAllCourtVenues(() -> courtVenueRepository.findAll(), null, NO_COURT_VENUES_FOUND);
        }
        List<String> epimsIdList = checkIfValidCsvIdentifiersAndReturnList(
            epimmsId,
            EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED
        );
        if (isListContainsTextIgnoreCase(epimsIdList, LocationRefConstants.ALL)) {
            return getAllCourtVenues(() -> courtVenueRepository.findAll(), null, NO_COURT_VENUES_FOUND);
        }
        checkForInvalidIdentifiersAndRemoveFromIdList(
            epimsIdList,
            ALPHA_NUMERIC_REGEX, log,
            loggingComponentName,
            EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED
        );

        List<CourtVenue> courtVenues = courtVenueRepository.findByEpimmsIdIn(epimsIdList);

        handleIfCourtVenuesEmpty(
            () -> isEmpty(courtVenues), NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID, epimsIdList.toString()
        );

        return getCourtVenueListResponse(courtVenues);
    }


    private List<LrdCourtVenueResponse> retrieveCourtVenuesByEpimmsIdAndCourtType(String epimmsId,
                                                                                  Integer courtTypeId,
                                                                                  String serviceCode) {

        if (epimmsId.strip().equalsIgnoreCase(LocationRefConstants.ALL)) {
            throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED, epimmsId));
        }
        List<String> epimsIdList = checkIfValidCsvIdentifiersAndReturnList(
            epimmsId,
            EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED
        );
        if (isListContainsTextIgnoreCase(epimsIdList, LocationRefConstants.ALL)) {
            throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED, epimmsId));
        }
        checkForInvalidIdentifiersAndRemoveFromIdList(
            epimsIdList,
            ALPHA_NUMERIC_REGEX, log,
            loggingComponentName,
            EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED
        );

        String courtTypeIdValue = (courtTypeId != null) ? courtTypeId.toString() : null;
        String serviceCodeValue = isNotBlank(serviceCode) ? serviceCode.toUpperCase() : null;
        List<CourtVenue> courtVenues = courtVenueRepository
            .findByCourtTypeIdServiceCodeAndEpimmsIdWithOpenCourtStatus(epimsIdList, courtTypeIdValue,
                                                                       serviceCodeValue);
        handleIfCourtVenuesEmpty(
            () -> isEmpty(courtVenues), NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID, epimsIdList.toString()
        );
        return getCourtVenueListResponse(courtVenues);
    }




    private List<LrdCourtVenueResponse> getAllCourtVenues(Supplier<List<CourtVenue>> courtVenueSupplier, String id,
        String noDataFoundMessage) {

        List<CourtVenue> courtVenues = courtVenueSupplier.get();
        handleIfCourtVenuesEmpty(() -> isEmpty(courtVenues), noDataFoundMessage, id);
        return getCourtVenueListResponse(courtVenues);
    }

    private List<LrdCourtVenueResponse> getCourtVenueListResponse(List<CourtVenue> courtVenues) {
        return courtVenues
            .stream()
            .map(LrdCourtVenueResponse::new)
            .toList();
    }

    private void handleIfCourtVenuesEmpty(BooleanSupplier courtVenueResponseVerifier,
                                          String noDataFoundMessage,
                                          String id) {
        if (courtVenueResponseVerifier.getAsBoolean()) {
            noDataFoundMessage = (isNotBlank(id)) ? String.format(noDataFoundMessage, id) : noDataFoundMessage;
            log.error("{} : {}", loggingComponentName, noDataFoundMessage);
            throw new ResourceNotFoundException(noDataFoundMessage);
        }
    }

    private List<LrdCourtVenueResponse> getLrdCourtVenueResponses(
        List<LrdCourtVenueResponse> inputLrdCourtVenueResponse,
        CourtVenueRequestParam courtVenueRequestParam) {

        List<LrdCourtVenueResponse> result = applyAdditionalFilters(
            inputLrdCourtVenueResponse,
            courtVenueRequestParam
        );
        if (isEmpty(result)) {
            throw new ResourceNotFoundException(NO_COURT_VENUES_FOUND);
        }
        return result;
    }

    private List<LrdCourtVenueResponse> applyAdditionalFilters(List<LrdCourtVenueResponse> inputLrdCourtVenueResponse,
        CourtVenueRequestParam courtVenueRequestParam) {

        List<Predicate<LrdCourtVenueResponse>> allPredicates = getPredicates(courtVenueRequestParam);


        return inputLrdCourtVenueResponse.stream()
            .filter(allPredicates.stream().reduce(x -> true, Predicate::and))
            .toList();

    }

    private List<Predicate<LrdCourtVenueResponse>> getPredicates(CourtVenueRequestParam courtVenueRequestParam) {

        List<Predicate<LrdCourtVenueResponse>> allPredicates = new ArrayList<>();

        String isHearingLocationValue = courtVenueRequestParam.getIsHearingLocation();

        if (IS_HEARING_LOCATION_Y.equalsIgnoreCase(isHearingLocationValue)
            || IS_HEARING_LOCATION_N.equalsIgnoreCase(isHearingLocationValue)) {
            allPredicates.add(
                courtVenue -> isHearingLocationValue.equalsIgnoreCase(courtVenue.getIsHearingLocation())
            );

        }

        String isCaseMgntLocationValue = courtVenueRequestParam.getIsCaseManagementLocation();

        if (IS_CASE_MANAGEMENT_LOCATION_Y.equalsIgnoreCase(isCaseMgntLocationValue)
            || IS_CASE_MANAGEMENT_LOCATION_N.equalsIgnoreCase(isCaseMgntLocationValue)) {
            allPredicates.add(
                courtVenue -> isCaseMgntLocationValue.equalsIgnoreCase(courtVenue.getIsCaseManagementLocation())
            );

        }

        String isTemporaryLocationValue = courtVenueRequestParam.getIsTemporaryLocation();

        if (IS_TEMPORARY_LOCATION_Y.equalsIgnoreCase(isTemporaryLocationValue)
            || IS_TEMPORARY_LOCATION_N.equalsIgnoreCase(isTemporaryLocationValue)) {
            allPredicates.add(
                courtVenue -> isTemporaryLocationValue.equalsIgnoreCase(courtVenue.getIsTemporaryLocation())
            );

        }

        String isLocationTypeValue = courtVenueRequestParam.getLocationType();

        if (StringUtils.isNotBlank(isLocationTypeValue)) {
            allPredicates.add(
                courtVenue -> isLocationTypeValue.equalsIgnoreCase(courtVenue.getLocationType())
            );

        }
        return allPredicates;
    }


    @Override
    public List<LrdCourtVenueV2Response> retrieveCourtVenueDetailsV2(String epimmsIds, String mrdVenueId,
                                                                     Integer courtTypeId, String serviceCode,
                                                                     Integer regionId, Integer clusterId,
                                                                     String courtVenueName,
                                                                     boolean epimmsIdWithCourtTypeOrServiceCodePresent,
                                                                     CourtVenueRequestParam courtVenueRequestParam) {
        List<CourtVenueV2> courtVenues = retrieveV2CourtVenues(epimmsIds, mrdVenueId, courtTypeId, serviceCode,
                                                               regionId, clusterId, courtVenueName,
                                                               epimmsIdWithCourtTypeOrServiceCodePresent,
                                                               courtVenueRequestParam);

        List<String> mrdVenueIds = courtVenues.stream()
            .map(CourtVenueV2::getMrdVenueId)
            .filter(StringUtils::isNotBlank)
            .map(String::toUpperCase)
            .distinct()
            .toList();

        Map<String, CourtVenueV2> venuesWithDetailsByMrdVenueId = mrdVenueIds.isEmpty() ? Map.of()
            : courtVenueV2Repository.findByMrdVenueIdInWithDetails(mrdVenueIds).stream()
                .collect(Collectors.toMap(cv -> cv.getMrdVenueId().toUpperCase(), cv -> cv, (a, b) -> a));

        Map<String, String> parentVenueIdsByEpimmsId = getParentVenueIdsByEpimmsId(courtVenues);

        return courtVenues.stream()
            .filter(cv -> StringUtils.isNotBlank(cv.getMrdVenueId()))
            .map(cv -> venuesWithDetailsByMrdVenueId.getOrDefault(cv.getMrdVenueId().toUpperCase(), cv))
            .map(courtVenue -> buildCourtVenueV2Response(courtVenue, parentVenueIdsByEpimmsId))
            .toList();
    }

    private List<CourtVenueV2> retrieveV2CourtVenues(String epimmsIds, String mrdVenueId, Integer courtTypeId,
                                                      String serviceCode, Integer regionId, Integer clusterId,
                                                      String courtVenueName,
                                                      boolean epimmsIdWithCourtTypeOrServiceCodePresent,
                                                      CourtVenueRequestParam courtVenueRequestParam) {
        List<CourtVenueV2> courtVenues;
        if (epimmsIdWithCourtTypeOrServiceCodePresent) {
            courtVenues = retrieveV2ByEpimmsIdAndCourtType(epimmsIds, courtTypeId, serviceCode);
        } else if (isNotBlank(epimmsIds)) {
            courtVenues = retrieveV2ByEpimmsId(epimmsIds);
        } else if (isNotBlank(mrdVenueId)) {
            courtVenues = retrieveV2ByMrdVenueId(mrdVenueId);
        } else if (isNotEmpty(serviceCode)) {
            courtVenues = courtVenueV2Repository.findByCourtTypeIdServiceCodeAndEpimsId(null, null,
                                                                                          serviceCode.toUpperCase());
        } else if (isNotEmpty(courtTypeId)) {
            courtVenues = courtVenueV2Repository.findByCourtTypeId(courtTypeId.toString());
        } else if (isNotEmpty(regionId)) {
            courtVenues = courtVenueV2Repository.findByRegionId(regionId.toString());
        } else if (isNotEmpty(clusterId)) {
            courtVenues = courtVenueV2Repository.findByClusterId(clusterId.toString());
        } else if (isNotEmpty(courtVenueName)) {
            courtVenues = courtVenueV2Repository.findByCourtVenueNameOrSiteName(courtVenueName.strip());
        } else {
            courtVenues = courtVenueV2Repository.findAllCourtVenues();
        }

        handleIfCourtVenuesV2Empty(() -> isEmpty(courtVenues), NO_COURT_VENUES_FOUND, null);
        List<CourtVenueV2> filtered = applyV2AdditionalFilters(courtVenues, courtVenueRequestParam);
        handleIfCourtVenuesV2Empty(() -> isEmpty(filtered), NO_COURT_VENUES_FOUND, null);
        return filtered;
    }

    private List<CourtVenueV2> retrieveV2ByEpimmsId(String epimmsId) {
        if (epimmsId.strip().equalsIgnoreCase(LocationRefConstants.ALL)) {
            return courtVenueV2Repository.findAllCourtVenues();
        }
        List<String> epimsIdList = checkIfValidCsvIdentifiersAndReturnList(
            epimmsId, EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED);
        if (isListContainsTextIgnoreCase(epimsIdList, LocationRefConstants.ALL)) {
            return courtVenueV2Repository.findAllCourtVenues();
        }
        checkForInvalidIdentifiersAndRemoveFromIdList(epimsIdList, ALPHA_NUMERIC_REGEX, log, loggingComponentName,
                                                      EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED);
        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findByEpimsIdIn(epimsIdList);
        handleIfCourtVenuesV2Empty(() -> isEmpty(courtVenues), NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID,
                                   epimsIdList.toString());
        return courtVenues;
    }

    private List<CourtVenueV2> retrieveV2ByMrdVenueId(String mrdVenueId) {
        String trimmedMrdVenueId = mrdVenueId.strip();
        if (!isRegexSatisfied(trimmedMrdVenueId, MRD_VENUE_ID_REGEX)) {
            throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED, mrdVenueId));
        }
        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findByMrdVenueId(trimmedMrdVenueId);
        handleIfCourtVenuesV2Empty(() -> isEmpty(courtVenues), NO_COURT_VENUES_FOUND_FOR_MRD_VENUE_ID,
                                   trimmedMrdVenueId);
        return courtVenues;
    }

    private List<CourtVenueV2> retrieveV2ByEpimmsIdAndCourtType(String epimmsId, Integer courtTypeId,
                                                                String serviceCode) {
        if (epimmsId.strip().equalsIgnoreCase(LocationRefConstants.ALL)) {
            throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED, epimmsId));
        }
        List<String> epimsIdList = checkIfValidCsvIdentifiersAndReturnList(
            epimmsId, EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED);
        if (isListContainsTextIgnoreCase(epimsIdList, LocationRefConstants.ALL)) {
            throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED, epimmsId));
        }
        checkForInvalidIdentifiersAndRemoveFromIdList(epimsIdList, ALPHA_NUMERIC_REGEX, log, loggingComponentName,
                                                      EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED);
        String courtTypeIdValue = (courtTypeId != null) ? courtTypeId.toString() : null;
        String serviceCodeValue = isNotBlank(serviceCode) ? serviceCode.toUpperCase() : null;
        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findByCourtTypeIdServiceCodeAndEpimsId(
            epimsIdList, courtTypeIdValue, serviceCodeValue);
        handleIfCourtVenuesV2Empty(() -> isEmpty(courtVenues), NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID,
                                   epimsIdList.toString());
        return courtVenues;
    }

    private List<CourtVenueV2> applyV2AdditionalFilters(List<CourtVenueV2> input, CourtVenueRequestParam requestParam) {
        if (requestParam == null) {
            return input;
        }
        List<Predicate<CourtVenueV2>> predicates = new ArrayList<>();
        String isHearingLocationValue = requestParam.getIsHearingLocation();
        if (IS_HEARING_LOCATION_Y.equalsIgnoreCase(isHearingLocationValue)
            || IS_HEARING_LOCATION_N.equalsIgnoreCase(isHearingLocationValue)) {
            predicates.add(cv -> isHearingLocationValue.equalsIgnoreCase(cv.getIsHearingLocation()));
        }
        String isCaseMgntLocationValue = requestParam.getIsCaseManagementLocation();
        if (IS_CASE_MANAGEMENT_LOCATION_Y.equalsIgnoreCase(isCaseMgntLocationValue)
            || IS_CASE_MANAGEMENT_LOCATION_N.equalsIgnoreCase(isCaseMgntLocationValue)) {
            predicates.add(cv -> isCaseMgntLocationValue.equalsIgnoreCase(cv.getIsCaseManagementLocation()));
        }
        String isTemporaryLocationValue = requestParam.getIsTemporaryLocation();
        if (IS_TEMPORARY_LOCATION_Y.equalsIgnoreCase(isTemporaryLocationValue)
            || IS_TEMPORARY_LOCATION_N.equalsIgnoreCase(isTemporaryLocationValue)) {
            predicates.add(cv -> isTemporaryLocationValue.equalsIgnoreCase(cv.getIsTemporaryLocation()));
        }
        String isLocationTypeValue = requestParam.getLocationType();
        if (StringUtils.isNotBlank(isLocationTypeValue)) {
            predicates.add(cv -> isLocationTypeValue.equalsIgnoreCase(cv.getLocationType()));
        }
        String mrdBuildingIdValue = requestParam.getMrdBuildingId();
        if (StringUtils.isNotBlank(mrdBuildingIdValue)) {
            predicates.add(cv -> mrdBuildingIdValue.equalsIgnoreCase(cv.getMrdBuildingLocationId()));
        }
        String courtStatusValue = requestParam.getCourtStatus();
        if (COURT_STATUS_OPEN.equalsIgnoreCase(courtStatusValue)
            || COURT_STATUS_CLOSED.equalsIgnoreCase(courtStatusValue)) {
            predicates.add(cv -> courtStatusValue.equalsIgnoreCase(
                cv.getCourtStatusCode() != null ? cv.getCourtStatusCode() : cv.getCourtStatus()));
        }
        return input.stream().filter(predicates.stream().reduce(x -> true, Predicate::and)).toList();
    }

    private void handleIfCourtVenuesV2Empty(BooleanSupplier verifier, String noDataFoundMessage, String id) {
        if (verifier.getAsBoolean()) {
            String message = (isNotBlank(id)) ? String.format(noDataFoundMessage, id) : noDataFoundMessage;
            log.error("{} : {}", loggingComponentName, message);
            throw new ResourceNotFoundException(message);
        }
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

    private LrdCourtVenueV2Response buildCourtVenueV2Response(CourtVenueV2 courtVenue,
                                                              Map<String, String> parentVenueIdsByEpimmsId) {
        List<String> courtUse = courtVenue.getUses().stream()
            .map(CourtVenueUse::getUseType)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .sorted()
            .toList();
        if (courtUse.isEmpty()) {
            courtUse = fallbackCourtUse(courtVenue);
        }

        List<LrdCourtVenueV2Response.ReferenceCode> referenceCodes = courtVenue.getReferenceCodes().stream()
            .filter(r -> StringUtils.isNotBlank(r.getType()) && StringUtils.isNotBlank(r.getValue()))
            .map(r -> LrdCourtVenueV2Response.ReferenceCode.builder().type(r.getType()).code(r.getValue()).build())
            .toList();
        if (referenceCodes.isEmpty()) {
            referenceCodes = fallbackReferenceCodes(courtVenue);
        }

        List<LrdCourtVenueV2Response.Url> urls = courtVenue.getUrls().stream()
            .filter(u -> StringUtils.isNotBlank(u.getType()) && StringUtils.isNotBlank(u.getUrl()))
            .map(u -> LrdCourtVenueV2Response.Url.builder().type(u.getType()).url(u.getUrl()).build())
            .toList();
        if (urls.isEmpty()) {
            urls = fallbackUrls(courtVenue);
        }

        var region = courtVenue.getRegion().orElse(null);
        var cluster = courtVenue.getCluster().orElse(null);
        var courtStatus = courtVenue.getCourtStatusRef();

        return LrdCourtVenueV2Response.builder()
            .mrdVenueId(courtVenue.getMrdVenueId())
            .epimsId(courtVenue.getEpimsId())
            .mrdBuildingId(courtVenue.getMrdBuildingLocationId())
            .serviceCode(courtVenue.getServiceCode())
            .courtStatusCode(courtVenue.getCourtStatusCode())
            .courtStatusDescription(courtStatus != null ? courtStatus.getCourtStatusDesc()
                : StringUtils.defaultIfBlank(courtVenue.getCourtStatus(), courtVenue.getCourtStatusCode()))
            .courtStatusDescriptionCy(courtStatus != null ? courtStatus.getCourtStatusDescCy() : null)
            .openDate(courtVenue.getCourtOpenDate().map(date -> date.toLocalDate().toString()).orElse(null))
            .closedDate(courtVenue.getClosedDate().map(date -> date.toLocalDate().toString()).orElse(null))
            .openForPublic(toOpenForPublicBoolean(courtVenue.getOpenForPublic()))
            .dxAddress(courtVenue.getDxAddress())
            .regionId(courtVenue.getRegionId())
            .regionName(region != null ? region.getDescription() : null)
            .regionNameCy(region != null ? region.getWelshDescription() : null)
            .clusterId(courtVenue.getClusterId())
            .clusterName(cluster != null ? cluster.getClusterName() : null)
            .clusterNameCy(cluster != null ? cluster.getWelshClusterName() : null)
            .locationType(courtVenue.getLocationType())
            .courtUse(courtUse)
            .parentLocation(courtVenue.getParentLocation())
            .parentVenueId(getParentVenueId(courtVenue.getParentLocation(), parentVenueIdsByEpimmsId))
            .districtRegistryVenueId(courtVenue.getDistrictRegistryVenueId())
            .appealCentreVenueId(courtVenue.getAppealCentreVenueId())
            .referenceCodes(referenceCodes)
            .urls(urls)
            .names(courtVenue.getNames().stream().map(this::toNameResponse).toList())
            .addresses(courtVenue.getAddresses().stream().map(this::toAddressResponse).toList())
            .contacts(courtVenue.getContacts().stream().map(this::toContactResponse).toList())
            .build();
    }

    private Boolean toOpenForPublicBoolean(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        return "Y".equalsIgnoreCase(value) || "YES".equalsIgnoreCase(value) || "TRUE".equalsIgnoreCase(value);
    }

    private List<String> fallbackCourtUse(CourtVenueV2 courtVenue) {
        List<String> uses = new ArrayList<>();
        if (VALUE_Y.equalsIgnoreCase(courtVenue.getIsHearingLocation())) {
            uses.add(USE_HEARING);
        }
        if (VALUE_Y.equalsIgnoreCase(courtVenue.getIsCaseManagementLocation())) {
            uses.add(USE_CASE_MANAGEMENT);
        }
        if (VALUE_Y.equalsIgnoreCase(courtVenue.getIsTemporaryLocation())) {
            uses.add(USE_TEMPORARY);
        }
        if (VALUE_Y.equalsIgnoreCase(courtVenue.getIsNightingaleCourt())) {
            uses.add(USE_NIGHTINGALE);
        }
        return uses;
    }

    private List<LrdCourtVenueV2Response.ReferenceCode> fallbackReferenceCodes(CourtVenueV2 courtVenue) {
        List<LrdCourtVenueV2Response.ReferenceCode> refs = new ArrayList<>();
        if (StringUtils.isNotBlank(courtVenue.getVenueOuCode())) {
            refs.add(LrdCourtVenueV2Response.ReferenceCode.builder()
                .type(REFERENCE_CODE_VENUE_OU_CODE).code(courtVenue.getVenueOuCode()).build());
        }
        if (StringUtils.isNotBlank(courtVenue.getCourtLocationCode())) {
            refs.add(LrdCourtVenueV2Response.ReferenceCode.builder()
                .type("COURT_LOCATION_CODE").code(courtVenue.getCourtLocationCode()).build());
        }
        return refs;
    }

    private List<LrdCourtVenueV2Response.Url> fallbackUrls(CourtVenueV2 courtVenue) {
        List<LrdCourtVenueV2Response.Url> urls = new ArrayList<>();
        if (StringUtils.isNotBlank(courtVenue.getServiceUrl())) {
            urls.add(LrdCourtVenueV2Response.Url.builder()
                .type(URL_TYPE_SERVICE).url(courtVenue.getServiceUrl()).build());
        }
        if (StringUtils.isNotBlank(courtVenue.getFactUrl())) {
            urls.add(LrdCourtVenueV2Response.Url.builder().type(URL_TYPE_FACT).url(courtVenue.getFactUrl()).build());
        }
        return urls;
    }

    private String getParentVenueId(String parentLocation, Map<String, String> parentVenueIdsByEpimmsId) {
        if (StringUtils.isBlank(parentLocation)) {
            return null;
        }
        return parentVenueIdsByEpimmsId.get(parentLocation.toUpperCase());
    }

    private LrdCourtVenueV2Response.Name toNameResponse(CourtVenueName name) {
        return LrdCourtVenueV2Response.Name.builder()
            .type(name.getType()).language(name.getLanguage()).name(name.getName()).build();
    }

    private LrdCourtVenueV2Response.Address toAddressResponse(CourtVenueAddress address) {
        return LrdCourtVenueV2Response.Address.builder()
            .type(address.getType()).address(address.getAddress()).postCode(address.getPostCode())
            .uprn(address.getUprn()).language(address.getLanguage()).build();
    }

    private LrdCourtVenueV2Response.Contact toContactResponse(CourtVenueContact contact) {
        return LrdCourtVenueV2Response.Contact.builder()
            .method(contact.getMethod()).type(contact.getType()).value(contact.getValue()).build();
    }
}
