package uk.gov.hmcts.reform.lrdapi.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourtVenueTest2 {

    @Test
    void testCourtVenueV2Builder() {
        Region region = new Region();
        region.setDescription("Region XYZ");
        region.setRegionId("123");

        CourtType courtType = new CourtType();
        courtType.setCourtTypeId("17");
        courtType.setTypeOfCourt("courtType");

        Cluster cluster = new Cluster();
        cluster.setClusterId("456");
        cluster.setClusterName("ClusterXYZ");

        CourtStatus courtStatus = new CourtStatus("OPEN", "Open", "Ar Agor");

        LocalDateTime now = LocalDateTime.now();

        CourtVenueV2 courtVenue = CourtVenueV2.builder()
            .mrdVenueId("MRD-1")
            .epimsId("123456")
            .region(region)
            .courtType(courtType)
            .cluster(cluster)
            .openForPublic(true)
            .courtStatus("Open")
            .courtStatusCode("OPEN")
            .courtStatusRef(courtStatus)
            .dxAddress("dxAddress")
            .courtOpenDate(now)
            .closedDate(now)
            .locationType("Court")
            .parentLocation("parent")
            .mrdBuildingLocationId("BLD-1")
            .serviceCode("AAA2")
            .districtRegistryVenueId("DR123")
            .appealCentreVenueId("AC123")
            .mrdCreatedTime(now)
            .mrdUpdatedTime(now)
            .mrdDeletedTime(now)
            .build();

        assertEquals("MRD-1", courtVenue.getMrdVenueId());
        assertEquals("123456", courtVenue.getEpimsId());
        assertEquals(region, courtVenue.getRegion().get());
        assertEquals(courtType, courtVenue.getCourtType());
        assertEquals(cluster, courtVenue.getCluster().get());
        assertEquals(true, courtVenue.getOpenForPublic());
        assertEquals("Open", courtVenue.getCourtStatus());
        assertEquals("OPEN", courtVenue.getCourtStatusCode());
        assertEquals(courtStatus, courtVenue.getCourtStatusRef());
        assertEquals("dxAddress", courtVenue.getDxAddress());
        assertEquals(now, courtVenue.getCourtOpenDate().get());
        assertEquals(now, courtVenue.getClosedDate().get());
        assertEquals("Court", courtVenue.getLocationType());
        assertEquals("parent", courtVenue.getParentLocation());
        assertEquals("BLD-1", courtVenue.getMrdBuildingLocationId());
        assertEquals("AAA2", courtVenue.getServiceCode());
        assertEquals("DR123", courtVenue.getDistrictRegistryVenueId());
        assertEquals("AC123", courtVenue.getAppealCentreVenueId());
        assertEquals(now, courtVenue.getMrdCreatedTime());
        assertEquals(now, courtVenue.getMrdUpdatedTime());
        assertEquals(now, courtVenue.getMrdDeletedTime());
        assertNotNull(courtVenue.getNames());
        assertNotNull(courtVenue.getAddresses());
        assertNotNull(courtVenue.getContacts());
        assertNotNull(courtVenue.getUses());
        assertNotNull(courtVenue.getUrls());
        assertNotNull(courtVenue.getReferenceCodes());
        assertTrue(courtVenue.getNames().isEmpty());
        assertTrue(courtVenue.getAddresses().isEmpty());
        assertTrue(courtVenue.getContacts().isEmpty());
        assertTrue(courtVenue.getUses().isEmpty());
        assertTrue(courtVenue.getUrls().isEmpty());
        assertTrue(courtVenue.getReferenceCodes().isEmpty());
    }

    @Test
    void testCourtVenueV2Setters() {
        Region region = new Region();
        region.setDescription("Region XYZ");
        region.setRegionId("123");

        CourtType courtType = new CourtType();
        courtType.setCourtTypeId("17");
        courtType.setTypeOfCourt("courtType");

        Cluster cluster = new Cluster();
        cluster.setClusterId("456");
        cluster.setClusterName("ClusterXYZ");

        CourtStatus courtStatus = new CourtStatus();
        courtStatus.setCourtStatusCode("CLOSED");
        courtStatus.setCourtStatusDesc("Closed");
        courtStatus.setCourtStatusDescCy("Ar Gau");

        LocalDateTime now = LocalDateTime.now();

        CourtVenueV2 courtVenue = new CourtVenueV2();
        courtVenue.setMrdVenueId("MRD-2");
        courtVenue.setEpimsId("654321");
        courtVenue.setRegion(region);
        courtVenue.setCourtType(courtType);
        courtVenue.setCluster(cluster);
        courtVenue.setOpenForPublic(false);
        courtVenue.setCourtStatus("Closed");
        courtVenue.setCourtStatusCode("CLOSED");
        courtVenue.setCourtStatusRef(courtStatus);
        courtVenue.setDxAddress("dxAddress2");
        courtVenue.setCourtOpenDate(now);
        courtVenue.setClosedDate(now);
        courtVenue.setLocationType("CTSC");
        courtVenue.setParentLocation("parent2");
        courtVenue.setMrdBuildingLocationId("BLD-2");
        courtVenue.setServiceCode("AAA6");
        courtVenue.setDistrictRegistryVenueId("DR456");
        courtVenue.setAppealCentreVenueId("AC456");
        courtVenue.setMrdCreatedTime(now);
        courtVenue.setMrdUpdatedTime(now);
        courtVenue.setMrdDeletedTime(now);

        assertEquals("MRD-2", courtVenue.getMrdVenueId());
        assertEquals("654321", courtVenue.getEpimsId());
        assertEquals("123", courtVenue.getRegion().get().getRegionId());
        assertEquals("17", courtVenue.getCourtType().getCourtTypeId());
        assertEquals("456", courtVenue.getCluster().get().getClusterId());
        assertEquals(false, courtVenue.getOpenForPublic());
        assertEquals("Closed", courtVenue.getCourtStatus());
        assertEquals("CLOSED", courtVenue.getCourtStatusCode());
        assertEquals("Closed", courtVenue.getCourtStatusRef().getCourtStatusDesc());
        assertEquals("dxAddress2", courtVenue.getDxAddress());
        assertEquals(now, courtVenue.getCourtOpenDate().get());
        assertEquals(now, courtVenue.getClosedDate().get());
        assertEquals("CTSC", courtVenue.getLocationType());
        assertEquals("parent2", courtVenue.getParentLocation());
        assertEquals("BLD-2", courtVenue.getMrdBuildingLocationId());
        assertEquals("AAA6", courtVenue.getServiceCode());
        assertEquals("DR456", courtVenue.getDistrictRegistryVenueId());
        assertEquals("AC456", courtVenue.getAppealCentreVenueId());
        assertEquals(now, courtVenue.getMrdCreatedTime());
        assertEquals(now, courtVenue.getMrdUpdatedTime());
        assertEquals(now, courtVenue.getMrdDeletedTime());
    }
}
