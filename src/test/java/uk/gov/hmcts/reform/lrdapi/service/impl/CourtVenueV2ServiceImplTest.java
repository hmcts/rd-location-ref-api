package uk.gov.hmcts.reform.lrdapi.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParamV2;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourtVenueV2ServiceImplTest {

    @Mock
    private CourtVenueV2Repository repository;

    private CourtVenueV2ServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CourtVenueV2ServiceImpl(repository, "test-component");
    }

    @Test
    void preparesFilterListsAsTrimmedUppercaseCodes() {
        assertEquals(List.of("HEARING", "CASE_MANAGEMENT"),
            service.prepareTypeCodes(" hearing, case_management ", "invalid"));
        assertEquals(List.of("AAA6", "BBB1"),
            service.prepareServiceCodes(" aaa6, bbb1 ", "invalid"));
        assertEquals(List.of("MAILING"),
            service.prepareAddressTypes(" mailing ", "invalid"));
        assertEquals(List.of("SITE"),
            service.prepareNameTypes(" site ", "invalid"));
        assertEquals(List.of("EN", "CY"),
            service.prepareLanguageCodes(" en, cy ", "invalid"));
    }

    @Test
    void emptyFilterValuesProduceEmptyLists() {
        assertEquals(List.of(), service.prepareTypeCodes(null, "invalid %s"));
        assertEquals(List.of(), service.prepareServiceCodes("  ", "invalid %s"));
        assertEquals(List.of(), service.prepareAddressTypes(null, "invalid %s"));
        assertEquals(List.of(), service.prepareNameTypes(null, "invalid %s"));
        assertEquals(List.of(), service.prepareLanguageCodes(null, "invalid %s"));
    }

    @Test
    void rejectsInvalidFilterValues() {
        assertThrows(InvalidRequestException.class, () -> service.prepareTypeCodes("HEARING$", "invalid %s"));
        assertThrows(InvalidRequestException.class, () -> service.prepareServiceCodes("AAA$", "invalid %s"));
        assertThrows(InvalidRequestException.class, () -> service.prepareAddressTypes("MAIL$", "invalid %s"));
        assertThrows(InvalidRequestException.class, () -> service.prepareNameTypes("SIT$", "invalid %s"));
        assertThrows(InvalidRequestException.class, () -> service.prepareLanguageCodes("E$", "invalid %s"));
    }

    @Test
    void usesEnglishAndEmptyListFlagsForUnspecifiedFilters() {
        when(repository.findBySearchString(
            eq("ABC"), eq(List.of("")), eq(true), eq(List.of("")), eq(true), eq(List.of("EN")),
            eq(List.of("")), eq(true), eq(null), eq(List.of("")), eq(true)
        )).thenReturn(List.of());

        assertThrows(ResourceNotFoundException.class, () -> service.retrieveCourtVenuesBySearchStringV2(
            CourtVenueRequestParamV2.builder()
                .searchString("ABC")
                .searchNameTypes(List.of())
                .searchAddressTypes(List.of())
                .searchLanguageCodes(List.of())
                .serviceCodes(List.of())
                .useMappingCodes(List.of())
                .build()
        ));

        verify(repository).findBySearchString(
            "ABC", List.of(""), true, List.of(""), true, List.of("EN"), List.of(""), true, null,
            List.of(""), true
        );
    }

    @Test
    void buildsResponseWhenParentLocationIsMissing() {
        CourtVenueV2 venue = CourtVenueV2.builder()
            .mrdVenueId("MRD-1")
            .build();
        when(repository.findBySearchString(
            eq("ABC"), eq(List.of("")), eq(true), eq(List.of("")), eq(true), eq(List.of("EN")),
            eq(List.of("")), eq(true), eq(null), eq(List.of("")), eq(true)
        )).thenReturn(List.of(venue));
        when(repository.findAll(ArgumentMatchers.<Specification<CourtVenueV2>>any())).thenReturn(List.of(venue));

        List<LrdCourtVenueV2Response> responses = service.retrieveCourtVenuesBySearchStringV2(
            CourtVenueRequestParamV2.builder()
                .searchString("ABC")
                .searchNameTypes(List.of())
                .searchAddressTypes(List.of())
                .searchLanguageCodes(List.of())
                .serviceCodes(List.of())
                .useMappingCodes(List.of())
                .build()
        );

        assertEquals(1, responses.size());
        assertEquals("MRD-1", responses.get(0).getMrdVenueId());
        assertNull(responses.get(0).getParentVenueId());
    }

    @Test
    void passesPreparedSearchFiltersAndLoadsDetailsWithSpecification() {
        CourtVenueV2 searchMatch = CourtVenueV2.builder()
            .mrdVenueId("MRD-1")
            .parentLocation("PARENT-EPIMS")
            .build();
        CourtVenueV2 detail = CourtVenueV2.builder()
            .mrdVenueId("MRD-1")
            .parentLocation("PARENT-EPIMS")
            .serviceCode("AAA6")
            .build();
        CourtVenueV2 parent = CourtVenueV2.builder()
            .mrdVenueId("MRD-PARENT")
            .epimsId("PARENT-EPIMS")
            .build();

        when(repository.findBySearchString(
            eq("ABC"), eq(List.of("SITE")), eq(false), eq(List.of("MAILING")), eq(false), eq(List.of("CY")),
            eq(List.of("AAA6")), eq(false), eq("CTSC"), eq(List.of("HEARING")), eq(false)
        )).thenReturn(List.of(searchMatch));
        when(repository.findAll(ArgumentMatchers.<Specification<CourtVenueV2>>any())).thenReturn(List.of(detail));
        when(repository.findByEpimsIdIn(List.of("PARENT-EPIMS"))).thenReturn(List.of(parent));

        List<LrdCourtVenueV2Response> responses = service.retrieveCourtVenuesBySearchStringV2(
            CourtVenueRequestParamV2.builder()
                .searchString("ABC")
                .searchNameTypes(List.of("SITE"))
                .searchAddressTypes(List.of("MAILING"))
                .searchLanguageCodes(List.of("CY"))
                .serviceCodes(List.of("AAA6"))
                .useMappingCodes(List.of("HEARING"))
                .locationType("CTSC")
                .build()
        );

        assertEquals(1, responses.size());
        assertEquals("MRD-1", responses.get(0).getMrdVenueId());
        assertEquals("AAA6", responses.get(0).getServiceCode());
        assertEquals("MRD-PARENT", responses.get(0).getParentVenueId());
        verify(repository).findAll(ArgumentMatchers.<Specification<CourtVenueV2>>any());
    }
}
