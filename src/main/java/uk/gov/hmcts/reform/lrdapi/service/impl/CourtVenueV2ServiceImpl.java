package uk.gov.hmcts.reform.lrdapi.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
import uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueAddress;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueContact;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueName;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParam;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.ObjectUtils.isEmpty;
import static org.apache.commons.lang3.ObjectUtils.isNotEmpty;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ALPHA_NUMERIC_REGEX;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.COURT_STATUS_CLOSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.COURT_STATUS_OPEN;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.MRD_VENUE_ID_REGEX;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_MRD_VENUE_ID;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkForInvalidIdentifiersAndRemoveFromIdList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkIfValidCsvIdentifiersAndReturnList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.isListContainsTextIgnoreCase;

@Slf4j
@Service
public class CourtVenueV2ServiceImpl implements CourtVenueV2Service {

    private static final String USE_HEARING = "HEARING";
    private static final String USE_CASE_MANAGEMENT = "CASE_MANAGEMENT";
    private static final String USE_TEMPORARY = "TEMPORARY";
    private static final String USE_NIGHTINGALE = "NIGHTINGALE";
    private static final String URL_TYPE_SERVICE = "SERVICE";
    private static final String URL_TYPE_FACT = "FACT";
    private static final String REFERENCE_CODE_VENUE_OU_CODE = "VENUE_OU_CODE";
    private static final String VALUE_Y = "Y";
    private static final String VALUE_N = "N";

    @Autowired
    CourtVenueV2Repository courtVenueV2Repository;

    @Value("${loggingComponentName}")
    private String loggingComponentName;

    @Override
    public List<LrdCourtVenueV2Response> retrieveCourtVenueDetailsV2(String epimsIds, String mrdVenueIds,
                                                                     String serviceCode, Integer regionId,
                                                                     Integer clusterId,
                                                                     String buildingLocationId,
                                                                     boolean epimmsIdWithServiceCodePresent,
                                                                     CourtVenueRequestParam courtVenueRequestParam) {
        List<CourtVenueV2> courtVenues = retrieveV2CourtVenues(
            epimsIds, mrdVenueIds, serviceCode, regionId, clusterId, buildingLocationId,
            epimmsIdWithServiceCodePresent, courtVenueRequestParam);

        List<String> venueIdsToLoadDetails = courtVenues.stream()
            .map(CourtVenueV2::getMrdVenueId)
            .filter(StringUtils::isNotBlank)
            .map(String::toUpperCase)
            .distinct()
            .toList();

        Map<String, CourtVenueV2> venuesWithDetailsByMrdVenueId = venueIdsToLoadDetails.isEmpty() ? Map.of()
            : courtVenueV2Repository.findByMrdVenueIdInWithDetails(venueIdsToLoadDetails).stream()
                .collect(Collectors.toMap(cv -> cv.getMrdVenueId().toUpperCase(), cv -> cv, (a, b) -> a));

        Map<String, String> parentVenueIdsByEpimmsId = getParentVenueIdsByEpimmsId(courtVenues);

        return courtVenues.stream()
            .filter(cv -> StringUtils.isNotBlank(cv.getMrdVenueId()))
            .map(cv -> venuesWithDetailsByMrdVenueId.getOrDefault(cv.getMrdVenueId().toUpperCase(), cv))
            .map(courtVenue -> buildCourtVenueV2Response(courtVenue, parentVenueIdsByEpimmsId))
            .toList();
    }

    protected List<CourtVenueV2> retrieveV2CourtVenues(String epimsIds, String mrdVenueIds, String serviceCode,
                                                        Integer regionId, Integer clusterId,
                                                        String buildingLocationId,
                                                        boolean epimmsIdWithServiceCodePresent,
                                                        CourtVenueRequestParam courtVenueRequestParam) {
        List<CourtVenueV2> courtVenues;
        if (epimmsIdWithServiceCodePresent) {
            courtVenues = retrieveV2ByEpimmsIdAndServiceCode(epimsIds, serviceCode);
        } else if (isNotBlank(epimsIds)) {
            courtVenues = retrieveV2ByEpimmsId(epimsIds);
        } else if (isNotBlank(mrdVenueIds)) {
            courtVenues = retrieveV2ByMrdVenueIds(mrdVenueIds);
        } else if (isNotBlank(buildingLocationId)) {
            courtVenues = courtVenueV2Repository.findByMrdBuildingLocationId(buildingLocationId.strip());
        } else if (isNotEmpty(serviceCode)) {
            courtVenues = courtVenueV2Repository.findByCourtTypeIdServiceCodeAndEpimsId(null, null,
                                                                                          serviceCode.toUpperCase());
        } else if (isNotEmpty(regionId)) {
            courtVenues = courtVenueV2Repository.findByRegionId(regionId.toString());
        } else if (isNotEmpty(clusterId)) {
            courtVenues = courtVenueV2Repository.findByClusterId(clusterId.toString());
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

    private List<CourtVenueV2> retrieveV2ByMrdVenueIds(String mrdVenueIds) {
        List<String> mrdVenueIdList = checkIfValidCsvIdentifiersAndReturnList(
            mrdVenueIds, EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED);
        checkForInvalidIdentifiersAndRemoveFromIdList(mrdVenueIdList, MRD_VENUE_ID_REGEX, log, loggingComponentName,
                                                      EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED);
        List<String> normalizedMrdVenueIds = mrdVenueIdList.stream()
            .map(mrdVenueId -> mrdVenueId.toUpperCase(Locale.ROOT))
            .toList();
        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findByMrdVenueIdIn(normalizedMrdVenueIds);
        handleIfCourtVenuesV2Empty(() -> isEmpty(courtVenues), NO_COURT_VENUES_FOUND_FOR_MRD_VENUE_ID,
                                   normalizedMrdVenueIds.toString());
        return courtVenues;
    }

    private List<CourtVenueV2> retrieveV2ByEpimmsIdAndServiceCode(String epimmsId, String serviceCode) {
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
        String serviceCodeValue = isNotBlank(serviceCode) ? serviceCode.toUpperCase() : null;
        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findByCourtTypeIdServiceCodeAndEpimsId(
            epimsIdList, null, serviceCodeValue);
        handleIfCourtVenuesV2Empty(() -> isEmpty(courtVenues), NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID,
                                   epimsIdList.toString());
        return courtVenues;
    }

    private List<CourtVenueV2> applyV2AdditionalFilters(List<CourtVenueV2> input, CourtVenueRequestParam requestParam) {
        if (requestParam == null) {
            return input;
        }
        List<Predicate<CourtVenueV2>> predicates = new ArrayList<>();
        String useMappingCodesValue = requestParam.getUseMappingCodes();
        if (StringUtils.isNotBlank(useMappingCodesValue)) {
            List<String> useMappingCodes = Arrays.stream(useMappingCodesValue.split(","))
                .map(String::strip)
                .map(code -> code.toUpperCase(Locale.ROOT))
                .toList();
            List<String> venueIds = input.stream()
                .map(CourtVenueV2::getMrdVenueId)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
            Set<String> matchingVenueIds = venueIds.isEmpty() ? Set.of()
                : courtVenueV2Repository.findMrdVenueIdsByUseMappingCodes(venueIds, useMappingCodes).stream()
                    .map(venueId -> venueId.toUpperCase(Locale.ROOT))
                    .collect(Collectors.toSet());
            predicates.add(cv -> (StringUtils.isNotBlank(cv.getMrdVenueId())
                                  && matchingVenueIds.contains(cv.getMrdVenueId().toUpperCase(Locale.ROOT)))
                || matchesLegacyUseMappingCode(cv, useMappingCodes));
        }
        String isLocationTypeValue = requestParam.getLocationType();
        if (StringUtils.isNotBlank(isLocationTypeValue)) {
            predicates.add(cv -> isLocationTypeValue.equalsIgnoreCase(cv.getLocationType()));
        }
        String courtStatusValue = requestParam.getCourtStatus();
        if (COURT_STATUS_OPEN.equalsIgnoreCase(courtStatusValue)
            || COURT_STATUS_CLOSED.equalsIgnoreCase(courtStatusValue)) {
            predicates.add(cv -> courtStatusValue.equalsIgnoreCase(
                cv.getCourtStatusCode() != null ? cv.getCourtStatusCode() : cv.getCourtStatus()));
        }
        return input.stream().filter(predicates.stream().reduce(x -> true, Predicate::and)).toList();
    }

    private boolean matchesLegacyUseMappingCode(CourtVenueV2 courtVenue, List<String> useMappingCodes) {
        return (useMappingCodes.contains(USE_HEARING)
                && VALUE_Y.equalsIgnoreCase(courtVenue.getIsHearingLocation()))
            || (useMappingCodes.contains(USE_CASE_MANAGEMENT)
                && VALUE_Y.equalsIgnoreCase(courtVenue.getIsCaseManagementLocation()))
            || (useMappingCodes.contains(USE_TEMPORARY)
                && VALUE_Y.equalsIgnoreCase(courtVenue.getIsTemporaryLocation()));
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
            .map(u -> LrdCourtVenueV2Response.Url.builder().type(u.getType()).urlValue(u.getUrl()).build())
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
            .openForPublic(courtVenue.getOpenForPublic())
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
                .type(URL_TYPE_SERVICE).urlValue(courtVenue.getServiceUrl()).build());
        }
        if (StringUtils.isNotBlank(courtVenue.getFactUrl())) {
            urls.add(LrdCourtVenueV2Response.Url.builder()
                .type(URL_TYPE_FACT).urlValue(courtVenue.getFactUrl()).build());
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
            .type(name.getType()).language(name.getLanguage()).nameValue(name.getName()).build();
    }

    private LrdCourtVenueV2Response.Address toAddressResponse(CourtVenueAddress address) {
        return LrdCourtVenueV2Response.Address.builder()
            .type(address.getType()).addressValue(address.getAddress()).postCode(address.getPostCode())
            .uprn(address.getUprn()).language(address.getLanguage()).build();
    }

    private LrdCourtVenueV2Response.Contact toContactResponse(CourtVenueContact contact) {
        return LrdCourtVenueV2Response.Contact.builder()
            .method(contact.getMethod()).type(contact.getType()).value(contact.getValue()).build();
    }
}
