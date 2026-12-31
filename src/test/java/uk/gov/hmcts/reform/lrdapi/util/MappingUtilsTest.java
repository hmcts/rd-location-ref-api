package uk.gov.hmcts.reform.lrdapi.util;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.lrdapi.domain.Cluster;
import uk.gov.hmcts.reform.lrdapi.domain.CourtStatus;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueAddress;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueContact;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueName;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueReferenceCode;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUrl;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.domain.Region;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class MappingUtilsTest {

    @Test
    void buildCourtVenueV2Response_baseProperties() {

        // GIVEN
        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .epimsId("epims_id")
            .mrdBuildingLocationId("building_id")
            .serviceCode("service_code")
            .courtStatusCode("court_status_code")
            .courtOpenDate(java.time.LocalDateTime.of(2021, 1, 1, 0, 0))
            .closedDate(java.time.LocalDateTime.of(2022, 2, 2, 0, 0))
            .openForPublic(true)
            .dxAddress("dx_address")
            .regionId("region_id")
            .clusterId("cluster_id")
            .locationType("location_type")
            .parentLocation("parent_location")
            .parentVenueId("parent_venue_id")
            .districtRegistryVenueId("district_registry_venue_id")
            .appealCentreVenueId("appeal_centre_venue_id")
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());
        assertEquals(originalCourtVenueV2.getEpimsId(), response.getEpimsId());
        assertEquals(originalCourtVenueV2.getMrdBuildingLocationId(), response.getMrdBuildingId());
        assertEquals(originalCourtVenueV2.getServiceCode(), response.getServiceCode());
        assertEquals(originalCourtVenueV2.getCourtStatusCode(), response.getCourtStatusCode());
        assertEquals(originalCourtVenueV2.getCourtOpenDate().orElseThrow().toLocalDate().toString(),
                     response.getOpenDate());
        assertEquals(originalCourtVenueV2.getClosedDate().orElseThrow().toLocalDate().toString(),
                     response.getClosedDate());
        assertEquals(originalCourtVenueV2.getOpenForPublic(), response.getOpenForPublic());
        assertEquals(originalCourtVenueV2.getDxAddress(), response.getDxAddress());
        assertEquals(originalCourtVenueV2.getRegionId(), response.getRegionId());
        assertEquals(originalCourtVenueV2.getClusterId(), response.getClusterId());
        assertEquals(originalCourtVenueV2.getLocationType(), response.getLocationType());
        assertEquals(originalCourtVenueV2.getParentLocation(), response.getParentLocation());
        assertEquals(originalCourtVenueV2.getParentVenueId(), response.getParentVenueId());
        assertEquals(originalCourtVenueV2.getDistrictRegistryVenueId(), response.getDistrictRegistryVenueId());
        assertEquals(originalCourtVenueV2.getAppealCentreVenueId(), response.getAppealCentreVenueId());
    }

    @Test
    void buildCourtVenueV2Response_withOptionalFieldsAndChildCollectionsMissing() {
        CourtVenueV2 courtVenue = CourtVenueV2.builder()
            .mrdVenueId("MRD-EMPTY")
            .build();

        var response = MappingUtils.buildCourtVenueV2Response(courtVenue);

        assertNotNull(response);
        assertEquals("MRD-EMPTY", response.getMrdVenueId());
        assertNull(response.getOpenDate());
        assertNull(response.getClosedDate());
        assertNull(response.getCourtStatusDescription());
        assertNull(response.getCourtStatusDescriptionCy());
        assertNull(response.getRegionName());
        assertNull(response.getRegionNameCy());
        assertNull(response.getClusterName());
        assertNull(response.getClusterNameCy());
        assertEquals(List.of(), response.getAddresses());
        assertEquals(List.of(), response.getContacts());
        assertEquals(List.of(), response.getCourtUse());
        assertEquals(List.of(), response.getNames());
        assertEquals(List.of(), response.getReferenceCodes());
        assertEquals(List.of(), response.getUrls());
    }

    @Test
    void buildCourtVenueV2Response_withChildTable_Address() {

        // GIVEN
        CourtVenueAddress originalCourtVenueAddress = new CourtVenueAddress();
        originalCourtVenueAddress.setType("TYPE");
        originalCourtVenueAddress.setLanguage("LANG");
        originalCourtVenueAddress.setAddress("address");
        originalCourtVenueAddress.setPostCode("postcode");
        originalCourtVenueAddress.setUprn("uprn");

        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .addresses(Set.of(originalCourtVenueAddress))
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());

        // Address mapping assertions
        assertEquals(1, response.getAddresses().size());
        assertEquals(originalCourtVenueAddress.getType(), response.getAddresses().get(0).getType());
        assertEquals(originalCourtVenueAddress.getLanguage(), response.getAddresses().get(0).getLanguage());
        assertEquals(originalCourtVenueAddress.getAddress(), response.getAddresses().get(0).getAddressValue());
        assertEquals(originalCourtVenueAddress.getPostCode(), response.getAddresses().get(0).getPostCode());
        assertEquals(originalCourtVenueAddress.getUprn(), response.getAddresses().get(0).getUprn());

    }

    @Test
    void buildCourtVenueV2Response_withChildTable_Contact() {

        // GIVEN
        CourtVenueContact originalCourtVenueContact = new CourtVenueContact();
        originalCourtVenueContact.setMethod("METHOD");
        originalCourtVenueContact.setType("TYPE");
        originalCourtVenueContact.setValue("value");

        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .contacts(Set.of(originalCourtVenueContact))
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());

        // Contract assertions
        assertEquals(1, response.getContacts().size());
        assertEquals(originalCourtVenueContact.getMethod(), response.getContacts().get(0).getMethod());
        assertEquals(originalCourtVenueContact.getType(), response.getContacts().get(0).getType());
        assertEquals(originalCourtVenueContact.getValue(), response.getContacts().get(0).getValue());

    }

    @Test
    void buildCourtVenueV2Response_withChildTable_Name() {

        // GIVEN
        CourtVenueName originalCourtVenueName = new CourtVenueName();
        originalCourtVenueName.setType("TYPE");
        originalCourtVenueName.setLanguage("LANG");
        originalCourtVenueName.setName("name");

        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .names(Set.of(originalCourtVenueName))
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());

        // Name assertions
        assertEquals(1, response.getNames().size());
        assertEquals(originalCourtVenueName.getType(), response.getNames().get(0).getType());
        assertEquals(originalCourtVenueName.getLanguage(), response.getNames().get(0).getLanguage());
        assertEquals(originalCourtVenueName.getName(), response.getNames().get(0).getNameValue());

    }

    @Test
    void buildCourtVenueV2Response_withChildTable_ReferenceCode() {

        // GIVEN
        CourtVenueReferenceCode originalCourtVenueReferenceCode = new CourtVenueReferenceCode();
        originalCourtVenueReferenceCode.setType("TYPE");
        originalCourtVenueReferenceCode.setValue("value");

        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .referenceCodes(Set.of(originalCourtVenueReferenceCode))
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());

        // ReferenceCode assertions
        assertEquals(1, response.getReferenceCodes().size());
        assertEquals(originalCourtVenueReferenceCode.getType(), response.getReferenceCodes().get(0).getType());
        assertEquals(originalCourtVenueReferenceCode.getValue(), response.getReferenceCodes().get(0).getCode());

    }

    @Test
    void buildCourtVenueV2Response_withChildTable_Url() {

        // GIVEN
        CourtVenueUrl originalCourtVenueUrl = new CourtVenueUrl();
        originalCourtVenueUrl.setType("TYPE");
        originalCourtVenueUrl.setUrl("url");

        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .urls(Set.of(originalCourtVenueUrl))
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());

        // URL assertions
        assertEquals(1, response.getUrls().size());
        assertEquals(originalCourtVenueUrl.getType(), response.getUrls().get(0).getType());
        assertEquals(originalCourtVenueUrl.getUrl(), response.getUrls().get(0).getUrlValue());

    }

    @Test
    void buildCourtVenueV2Response_withCluster() {

        // GIVEN
        Cluster originalCluster = new Cluster();
        originalCluster.setClusterId("1");
        originalCluster.setClusterName("Cluster 1");
        originalCluster.setWelshClusterName("Welsh Cluster");

        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .clusterId(originalCluster.getClusterId())
            .cluster(originalCluster)
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());
        assertEquals(originalCluster.getClusterId(), response.getClusterId());
        assertEquals(originalCluster.getClusterName(), response.getClusterName());
        assertEquals(originalCluster.getWelshClusterName(), response.getClusterNameCy());

    }

    @Test
    void buildCourtVenueV2Response_withoutCluster() {

        // GIVEN
        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .clusterId("2")
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());
        assertEquals(originalCourtVenueV2.getClusterId(), response.getClusterId());

    }

    @Test
    void buildCourtVenueV2Response_withRegion() {

        // GIVEN
        Region originalRegion = new Region();
        originalRegion.setRegionId("1");
        originalRegion.setDescription("Region 1");
        originalRegion.setWelshDescription("Welsh Region");

        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .regionId(originalRegion.getRegionId())
            .region(originalRegion)
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());
        assertEquals(originalRegion.getRegionId(), response.getRegionId());
        assertEquals(originalRegion.getDescription(), response.getRegionName());
        assertEquals(originalRegion.getWelshDescription(), response.getRegionNameCy());

    }

    @Test
    void buildCourtVenueV2Response_withoutRegion() {

        // GIVEN
        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .regionId("2")
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());
        assertEquals(originalCourtVenueV2.getRegionId(), response.getRegionId());

    }

    @Test
    void buildCourtVenueV2Response_withStatus() {

        // GIVEN
        CourtStatus originalCourtStatus = new CourtStatus();
        originalCourtStatus.setCourtStatusCode("Status 1");
        originalCourtStatus.setCourtStatusDesc("Status Description");
        originalCourtStatus.setCourtStatusDescCy("Welsh Status");

        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .courtStatusCode(originalCourtStatus.getCourtStatusCode())
            .courtStatusRef(originalCourtStatus)
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());
        assertEquals(originalCourtStatus.getCourtStatusCode(), response.getCourtStatusCode());
        assertEquals(originalCourtStatus.getCourtStatusDesc(), response.getCourtStatusDescription());
        assertEquals(originalCourtStatus.getCourtStatusDescCy(), response.getCourtStatusDescriptionCy());

    }

    @Test
    void buildCourtVenueV2Response_withoutStatus() {

        // GIVEN
        CourtVenueV2 originalCourtVenueV2 = CourtVenueV2.builder()
            .mrdVenueId("MRD-123")
            .courtStatusCode("status 2")
            .build();

        // WHEN
        var response = MappingUtils.buildCourtVenueV2Response(originalCourtVenueV2);

        // THEN
        assertNotNull(response);
        assertEquals(originalCourtVenueV2.getMrdVenueId(), response.getMrdVenueId());
        assertEquals(originalCourtVenueV2.getCourtStatusCode(), response.getCourtStatusCode());

    }
}
