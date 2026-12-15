package uk.gov.hmcts.reform.lrdapi.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueAddress;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueContact;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueName;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.ObjectUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Slf4j
@Service
public class CourtVenueV2ServiceImpl implements CourtVenueV2Service {


    @Autowired
    CourtVenueV2Repository courtVenueV2Repository;

    @Value("${loggingComponentName}")
    private String loggingComponentName;

    @Override
    public List<LrdCourtVenueV2Response> retrieveCourtVenuesBySearchStringV2(String searchString,
                                                                             String searchAddressTypes,
                                                                             String searchLanguageCodes,
                                                                             String searchNameTypes,
                                                                             String serviceCodes,
                                                                             String locationType,
                                                                             String useMappingCode) {
        List<String> languageCodes = parseCsv(searchLanguageCodes).stream()
            .map(s -> s.toUpperCase(Locale.ROOT))
            .toList();
        if (languageCodes.isEmpty()) {
            languageCodes = List.of("EN"); // default when not supplied
        }

        List<String> nameTypes = parseCsv(searchNameTypes).stream()
            .map(s -> s.toUpperCase(Locale.ROOT))
            .toList();
        List<String> addressTypes = parseCsv(searchAddressTypes).stream()
            .map(s -> s.toUpperCase(Locale.ROOT))
            .toList();
        List<String> serviceCodeList = parseCsv(serviceCodes).stream()
            .map(s -> s.toUpperCase(Locale.ROOT))
            .toList();
        List<String> useMappingCodes = parseCsv(useMappingCode).stream()
            .map(s -> s.toUpperCase(Locale.ROOT))
            .toList();

        boolean noNameTypes = nameTypes.isEmpty();
        boolean noAddressTypes = addressTypes.isEmpty();
        boolean noServiceCodes = serviceCodeList.isEmpty();
        boolean noUseMappingCodes = useMappingCodes.isEmpty();

        // avoid empty-IN bind issues when a list means "no restriction"
        List<String> nameTypesParam = noNameTypes ? List.of("") : nameTypes;
        List<String> addressTypesParam = noAddressTypes ? List.of("") : addressTypes;
        List<String> serviceCodesParam = noServiceCodes ? List.of("") : serviceCodeList;
        List<String> useMappingCodesParam = noUseMappingCodes ? List.of("") : useMappingCodes;

        String locationTypeParam = StringUtils.stripToNull(locationType);

        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findBySearchString(
            searchString.toUpperCase(Locale.ROOT),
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

        handleIfCourtVenuesEmpty(
            () -> isEmpty(courtVenues),
            "No court venues found for search criteria: " + searchString,
            null
        );

        return buildResponses(courtVenues);
    }

    private List<String> parseCsv(String value) {
        if (StringUtils.isBlank(value)) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
            .map(String::strip)
            .filter(StringUtils::isNotBlank)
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


    private List<LrdCourtVenueV2Response> buildResponses(List<CourtVenueV2> courtVenues) {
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
            .parentLocation(courtVenue.getParentLocation())
            .parentVenueId(getParentVenueId(courtVenue.getParentLocation(), parentVenueIdsByEpimmsId))
            .districtRegistryVenueId(courtVenue.getDistrictRegistryVenueId())
            .appealCentreVenueId(courtVenue.getAppealCentreVenueId())
            .courtUse(courtUse)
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
