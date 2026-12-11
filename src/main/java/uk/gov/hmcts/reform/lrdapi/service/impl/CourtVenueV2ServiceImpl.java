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
        List<String> courtUse = courtVenue.getUses().stream()
            .map(CourtVenueUse::getUseType)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .sorted()
            .toList();
        if (courtUse.isEmpty()) {
            courtUse = List.of();
        }

        List<LrdCourtVenueV2Response.ReferenceCode> referenceCodes = courtVenue.getReferenceCodes().stream()
            .filter(r -> StringUtils.isNotBlank(r.getType()) && StringUtils.isNotBlank(r.getValue()))
            .map(r -> LrdCourtVenueV2Response.ReferenceCode.builder().type(r.getType()).code(r.getValue()).build())
            .toList();
        if (referenceCodes.isEmpty()) {
            referenceCodes = List.of();
        }

        List<LrdCourtVenueV2Response.Url> urls = courtVenue.getUrls().stream()
            .filter(u -> StringUtils.isNotBlank(u.getType()) && StringUtils.isNotBlank(u.getUrl()))
            .map(u -> LrdCourtVenueV2Response.Url.builder().type(u.getType()).urlValue(u.getUrl()).build())
            .toList();
        if (urls.isEmpty()) {
            urls = List.of();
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
                                        : StringUtils.isNotBlank(courtVenue.getCourtStatus())
                ? courtVenue.getCourtStatus() : courtVenue.getCourtStatusCode())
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

    private String getParentVenueId(String parentLocation, Map<String, String> parentVenueIdsByEpimmsId) {
        if (StringUtils.isBlank(parentLocation)) {
            return null;
        }
        return parentVenueIdsByEpimmsId.get(parentLocation.toUpperCase());
    }




}
