package uk.gov.hmcts.reform.lrdapi.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.BooleanUtils.isFalse;
import static org.apache.commons.lang3.ObjectUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.logging.log4j.util.Strings.isBlank;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ALPHA_NUMERIC_REGEX_WITHOUT_UNDERSCORE;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_SERVICE_CODE_SPCL_CHAR;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.isRegexSatisfied;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueAddress;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueContact;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueName;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

@Slf4j
@Service
public class CourtVenueV2ServiceImpl implements CourtVenueV2Service {


    @Autowired
    CourtVenueV2Repository courtVenueV2Repository;

    @Value("${loggingComponentName}")
    private String loggingComponentName;
    @Override
    public List<LrdCourtVenueV2Response> retrieveCourtVenuesByServiceCodeV2(String serviceCode) {
        String trimmedServiceCode = validateServiceCode(serviceCode);
        String serviceCodeIgnoreCase = trimmedServiceCode.toUpperCase();

        log.info("{} : Obtaining court venues v2 for service code: {}", loggingComponentName, trimmedServiceCode);

        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findByServiceCode(serviceCodeIgnoreCase);

        handleIfCourtVenuesEmpty(
            () -> isEmpty(courtVenues),
            "No court venues found for the given service code " + trimmedServiceCode,
            trimmedServiceCode
        );

        return buildCourtVenueV2Responses(courtVenues);
    }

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

    private void handleIfCourtVenuesEmpty(BooleanSupplier courtVenueResponseVerifier,
                                          String noDataFoundMessage,
                                          String id) {
        if (courtVenueResponseVerifier.getAsBoolean()) {
            noDataFoundMessage = (isNotBlank(id)) ? String.format(noDataFoundMessage, id) : noDataFoundMessage;
            log.error("{} : {}", loggingComponentName, noDataFoundMessage);
            throw new ResourceNotFoundException(noDataFoundMessage);
        }
    }


    private List<LrdCourtVenueV2Response> buildCourtVenueV2Responses(List<CourtVenueV2> courtVenues) {
        Map<String, String> parentVenueIdsByEpimmsId = getParentVenueIdsByEpimmsId(courtVenues);
        return courtVenues.stream()
            .map(courtVenue -> buildCourtVenueV2Response(courtVenue, parentVenueIdsByEpimmsId))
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

    private LrdCourtVenueV2Response buildCourtVenueV2Response(CourtVenueV2 courtVenue,
                                                              Map<String, String> parentVenueIdsByEpimmsId) {
        List<String> courtUseCodes = courtVenue.getUses().stream()
            .map(CourtVenueUse::getUseType)
            .filter(StringUtils::isNotBlank)
            .map(String::toUpperCase)
            .collect(Collectors.toSet())
            .stream()
            .sorted()
            .toList();

        var region = courtVenue.getRegion().orElse(null);
        var cluster = courtVenue.getCluster().orElse(null);
        var courtStatus = courtVenue.getCourtStatusRef();
        String courtStatusValue = StringUtils.isNotBlank(courtVenue.getCourtStatusCode())
            ? courtVenue.getCourtStatusCode()
            : courtStatus != null ? courtStatus.getCourtStatusCode()
                : courtVenue.getCourtStatus();

        String venueOuCode = courtVenue.getReferenceCodes().stream()
            .filter(r -> "VENUE_OU_CODE".equalsIgnoreCase(r.getType()) && StringUtils.isNotBlank(r.getValue()))
            .map(r -> r.getValue())
            .findFirst()
            .orElse(null);

        String serviceUrl = courtVenue.getUrls().stream()
            .filter(u -> "SERVICE".equalsIgnoreCase(u.getType()) && StringUtils.isNotBlank(u.getUrl()))
            .map(u -> u.getUrl())
            .findFirst()
            .orElse(null);

        String factUrl = courtVenue.getUrls().stream()
            .filter(u -> "FACT".equalsIgnoreCase(u.getType()) && StringUtils.isNotBlank(u.getUrl()))
            .map(u -> u.getUrl())
            .findFirst()
            .orElse(null);

        return LrdCourtVenueV2Response.builder()
            .mrdVenueId(courtVenue.getMrdVenueId())
            .epimsId(courtVenue.getEpimsId())
            .mrdBuildingId(courtVenue.getMrdBuildingLocationId())
            .serviceCode(courtVenue.getServiceCode())
            .courtStatus(courtStatusValue)
            .openDate(courtVenue.getCourtOpenDate().map(date -> date.toLocalDate().toString()).orElse(null))
            .closedDate(courtVenue.getClosedDate().map(date -> date.toLocalDate().toString()).orElse(null))
            .openForPublic(courtVenue.getOpenForPublic() == null ? null : (courtVenue.getOpenForPublic() ? "YES" : "NO"))
            .dxAddress(courtVenue.getDxAddress())
            .region(courtVenue.getRegionId())
            .cluster(courtVenue.getClusterId())
            .locationType(courtVenue.getLocationType())
            .courtUse(LrdCourtVenueV2Response.CourtUse.builder()
                .hearingLocation(courtUseCodes.contains("HEARING"))
                .caseManagementLocation(courtUseCodes.contains("CASE_MANAGEMENT"))
                .districtRegistry(courtUseCodes.contains("DISTRICT_REGISTRY"))
                .temporaryLocation(courtUseCodes.contains("TEMPORARY_LOCATION"))
                .nightingaleCourt(courtUseCodes.contains("NIGHTINGALE_COURT"))
                .appealCentre(courtUseCodes.contains("APPEAL_CENTRE"))
                .build())
            .parentLocation(courtVenue.getParentLocation())
            .parentVenueId(getParentVenueId(courtVenue.getParentLocation(), parentVenueIdsByEpimmsId))
            .districtRegistryVenueId(courtVenue.getDistrictRegistryVenueId())
            .appealCentreVenueId(courtVenue.getAppealCentreVenueId())
            .venueOuCode(venueOuCode)
            .serviceUrl(serviceUrl)
            .factUrl(factUrl)
            .names(courtVenue.getNames().stream().map(this::toNameResponse).toList())
            .addresses(courtVenue.getAddresses().stream().map(this::toAddressResponse).toList())
            .contacts(courtVenue.getContacts().stream().map(this::toContactResponse).toList())
            .build();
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

    private String getParentVenueId(String parentLocation, Map<String, String> parentVenueIdsByEpimmsId) {
        if (StringUtils.isBlank(parentLocation)) {
            return null;
        }
        return parentVenueIdsByEpimmsId.get(parentLocation.toUpperCase());
    }




}
