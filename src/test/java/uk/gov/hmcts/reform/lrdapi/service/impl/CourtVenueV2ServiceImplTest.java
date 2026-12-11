package uk.gov.hmcts.reform.lrdapi.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.Cluster;
import uk.gov.hmcts.reform.lrdapi.domain.CourtStatus;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueAddress;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueContact;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueName;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueReferenceCode;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUrl;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.domain.Region;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourtVenueV2ServiceImplTest {

    @InjectMocks
    private CourtVenueV2ServiceImpl courtVenueV2Service;

    @Mock
    private CourtVenueV2Repository courtVenueV2Repository;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(courtVenueV2Service, "loggingComponentName", "lrd_api");
    }

    @Test
    void retrieveCourtVenuesByServiceCodeV2_returnsMappedResponse() {
        CourtVenueV2 courtVenue = buildCourtVenueV2("MRD-1", "12345", "366559");
        CourtVenueV2 parentVenue = CourtVenueV2.builder()
            .mrdVenueId("MRD-PARENT")
            .epimsId("366559")
            .build();

        when(courtVenueV2Repository.findByServiceCode("AAA6")).thenReturn(List.of(courtVenue));
        when(courtVenueV2Repository.findByEpimsIdIn(List.of("366559"))).thenReturn(List.of(parentVenue));

        List<LrdCourtVenueV2Response> responses = courtVenueV2Service.retrieveCourtVenuesByServiceCodeV2("aaa6");

        assertThat(responses).hasSize(1);
        LrdCourtVenueV2Response response = responses.get(0);
        assertThat(response.getMrdVenueId()).isEqualTo("MRD-1");
        assertThat(response.getEpimsId()).isEqualTo("12345");
        assertThat(response.getMrdBuildingId()).isEqualTo("MRD-BLD-1");
        assertThat(response.getServiceCode()).isEqualTo("AAA6");
        assertThat(response.getCourtStatusCode()).isEqualTo("OPEN");
        assertThat(response.getCourtStatusDescription()).isEqualTo("Open");
        assertThat(response.getOpenDate()).isEqualTo("2020-01-01");
        assertThat(response.getClosedDate()).isEqualTo("2025-12-31");
        assertThat(response.getOpenForPublic()).isTrue();
        assertThat(response.getDxAddress()).isEqualTo("DX 123");
        assertThat(response.getRegionId()).isEqualTo("7");
        assertThat(response.getRegionName()).isEqualTo("Region 7");
        assertThat(response.getClusterId()).isEqualTo("8");
        assertThat(response.getClusterName()).isEqualTo("Cluster 8");
        assertThat(response.getLocationType()).isEqualTo("CTSC");
        assertThat(response.getParentLocation()).isEqualTo("366559");
        assertThat(response.getParentVenueId()).isEqualTo("MRD-PARENT");
        assertThat(response.getDistrictRegistryVenueId()).isEqualTo("DR-1");
        assertThat(response.getAppealCentreVenueId()).isEqualTo("AC-1");
        assertThat(response.getReferenceCodes()).containsExactly(
            LrdCourtVenueV2Response.ReferenceCode.builder().type("VENUE_OU_CODE").code("VOU123").build());
        assertThat(response.getUrls()).containsExactlyInAnyOrder(
            LrdCourtVenueV2Response.Url.builder()
                .type("SERVICE").urlValue("https://service.example.gov.uk").build(),
            LrdCourtVenueV2Response.Url.builder()
                .type("FACT").urlValue("https://fact.example.gov.uk").build());

        assertThat(response.getCourtUse()).containsExactly("CASE_MANAGEMENT", "hearing");

        assertThat(response.getNames()).containsExactly(
            LrdCourtVenueV2Response.Name.builder().type("SITE").language("EN").nameValue("Site Name").build());
        assertThat(response.getAddresses()).containsExactly(
            LrdCourtVenueV2Response.Address.builder()
                .type("MAILING").addressValue("1 Street").postCode("AB1 2CD").uprn("123").language("EN").build());
        assertThat(response.getContacts()).containsExactly(
            LrdCourtVenueV2Response.Contact.builder()
                .method("EMAIL").type("CONTACT").value("test@example.gov.uk").build());

        verify(courtVenueV2Repository).findByServiceCode("AAA6");
    }

    @Test
    void retrieveCourtVenuesByServiceCodeV2_returnsNotFoundWhenNoVenues() {
        when(courtVenueV2Repository.findByServiceCode("AAA1")).thenReturn(List.of());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
            () -> courtVenueV2Service.retrieveCourtVenuesByServiceCodeV2("AAA1"));

        assertEquals("No court venues found for the given service code AAA1", ex.getMessage());
    }

    @Test
    void retrieveCourtVenuesByServiceCodeV2_noParentLocation_skipsParentLookup() {
        CourtVenueV2 courtVenue = buildCourtVenueV2("MRD-2", "99999", null);

        when(courtVenueV2Repository.findByServiceCode("AAA6")).thenReturn(List.of(courtVenue));

        List<LrdCourtVenueV2Response> responses = courtVenueV2Service.retrieveCourtVenuesByServiceCodeV2("AAA6");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getParentVenueId()).isNull();
        verify(courtVenueV2Repository, never()).findByEpimsIdIn(anyList());
    }

    private CourtVenueV2 buildCourtVenueV2(String mrdVenueId, String epimsId, String parentLocation) {
        CourtVenueV2 courtVenue = CourtVenueV2.builder()
            .mrdVenueId(mrdVenueId)
            .epimsId(epimsId)
            .mrdBuildingLocationId("MRD-BLD-1")
            .serviceCode("AAA6")
            .courtStatusCode("OPEN")
            .courtStatusRef(new CourtStatus("OPEN", "Open", "Ar Agor"))
            .courtOpenDate(LocalDateTime.of(2020, 1, 1, 0, 0))
            .closedDate(LocalDateTime.of(2025, 12, 31, 0, 0))
            .openForPublic(Boolean.TRUE)
            .dxAddress("DX 123")
            .regionId("7")
            .clusterId("8")
            .locationType("CTSC")
            .parentLocation(parentLocation)
            .districtRegistryVenueId("DR-1")
            .appealCentreVenueId("AC-1")
            .names(Set.of(new CourtVenueName(mrdVenueId, "SITE", "EN", "Site Name")))
            .addresses(Set.of(new CourtVenueAddress(mrdVenueId, "MAILING", "EN", "1 Street", "AB1 2CD", "123")))
            .contacts(Set.of(new CourtVenueContact(mrdVenueId, "EMAIL", "CONTACT", "test@example.gov.uk")))
            .uses(Set.of(new CourtVenueUse(mrdVenueId, "hearing"), new CourtVenueUse(mrdVenueId, "CASE_MANAGEMENT")))
            .urls(Set.of(new CourtVenueUrl(mrdVenueId, "SERVICE", "https://service.example.gov.uk"),
                         new CourtVenueUrl(mrdVenueId, "FACT", "https://fact.example.gov.uk")))
            .referenceCodes(Set.of(new CourtVenueReferenceCode(mrdVenueId, "VENUE_OU_CODE", "VOU123")))
            .build();
        courtVenue.setRegion(new Region("7", "Region 7", "Rhanbarth 7"));
        courtVenue.setCluster(new Cluster("8", "Cluster 8", "Clwstwr 8"));
        return courtVenue;
    }
}
