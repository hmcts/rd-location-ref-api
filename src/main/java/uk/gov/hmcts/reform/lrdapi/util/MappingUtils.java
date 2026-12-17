package uk.gov.hmcts.reform.lrdapi.util;

import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueAddress;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueContact;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueName;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueReferenceCode;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUrl;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;

import java.util.List;

public class MappingUtils {

    private MappingUtils() {

    }

    public static LrdCourtVenueV2Response buildCourtVenueV2Response(CourtVenueV2 courtVenue) {

        var region = courtVenue.getRegion().orElse(null);
        var cluster = courtVenue.getCluster().orElse(null);
        var courtStatus = courtVenue.getCourtStatusRef();

        List<LrdCourtVenueV2Response.Address> addresses = courtVenue.getAddresses().stream()
            .map(MappingUtils::toAddressResponse).toList();

        List<LrdCourtVenueV2Response.Contact> contacts = courtVenue.getContacts().stream()
            .map(MappingUtils::toContactResponse).toList();

        List<String> courtUse = courtVenue.getUses().stream()
            .map(CourtVenueUse::getUseType)
            .distinct()
            .sorted()
            .toList();

        List<LrdCourtVenueV2Response.Name> names = courtVenue.getNames().stream()
            .map(MappingUtils::toNameResponse).toList();

        List<LrdCourtVenueV2Response.ReferenceCode> referenceCodes = courtVenue.getReferenceCodes().stream()
            .map(MappingUtils::toReferenceCodeResponse)
            .toList();

        List<LrdCourtVenueV2Response.Url> urls = courtVenue.getUrls().stream()
            .map(MappingUtils::toUrlResponse)
            .toList();

        return LrdCourtVenueV2Response.builder()
            .mrdVenueId(courtVenue.getMrdVenueId())
            .epimsId(courtVenue.getEpimsId())
            .mrdBuildingId(courtVenue.getMrdBuildingLocationId())
            .serviceCode(courtVenue.getServiceCode())
            .courtStatusCode(courtVenue.getCourtStatusCode())
            .courtStatusDescription(courtStatus != null ? courtStatus.getCourtStatusDesc() : null)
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
            .parentVenueId(courtVenue.getParentVenueId())
            .districtRegistryVenueId(courtVenue.getDistrictRegistryVenueId())
            .appealCentreVenueId(courtVenue.getAppealCentreVenueId())
            .addresses(addresses)
            .contacts(contacts)
            .courtUse(courtUse)
            .names(names)
            .referenceCodes(referenceCodes)
            .urls(urls)
            .build();
    }

    private static LrdCourtVenueV2Response.Address toAddressResponse(CourtVenueAddress address) {
        return LrdCourtVenueV2Response.Address.builder()
            .type(address.getType())
            .language(address.getLanguage())
            .addressValue(address.getAddress())
            .postCode(address.getPostCode())
            .uprn(address.getUprn())
            .build();
    }

    private static LrdCourtVenueV2Response.Contact toContactResponse(CourtVenueContact contact) {
        return LrdCourtVenueV2Response.Contact.builder()
            .method(contact.getMethod())
            .type(contact.getType())
            .value(contact.getValue())
            .build();
    }

    private static LrdCourtVenueV2Response.Name toNameResponse(CourtVenueName name) {
        return LrdCourtVenueV2Response.Name.builder()
            .type(name.getType())
            .language(name.getLanguage())
            .nameValue(name.getName())
            .build();
    }

    private static LrdCourtVenueV2Response.ReferenceCode toReferenceCodeResponse(CourtVenueReferenceCode referenceCode) {
        return LrdCourtVenueV2Response.ReferenceCode.builder()
            .type(referenceCode.getType())
            .code(referenceCode.getValue())
            .build();
    }

    private static LrdCourtVenueV2Response.Url toUrlResponse(CourtVenueUrl url) {
        return LrdCourtVenueV2Response.Url.builder()
            .type(url.getType())
            .urlValue(url.getUrl())
            .build();
    }

}
