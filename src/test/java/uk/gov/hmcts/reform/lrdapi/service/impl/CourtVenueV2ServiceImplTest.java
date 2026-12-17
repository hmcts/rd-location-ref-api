package uk.gov.hmcts.reform.lrdapi.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParamV2;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourtVenueV2ServiceImplTest {

    @InjectMocks
    CourtVenueV2ServiceImpl cut;

    @Mock
    CourtVenueV2Repository courtVenueV2Repository;

    @ParameterizedTest
    @NullAndEmptySource
    void test_prepareEpimsIds_returnEmpty_whenEpimsIdsInputNullOrEmpty(String epimsIds) {

        // GIVEN
        String serviceCode = "ANY1";

        // WHEN
        List<String> response = cut.prepareEpimsIds(epimsIds, serviceCode);

        // THEN
        assertNotNull(response);
        assertTrue(response.isEmpty());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ALL", "123,ALL", "ALL,456"})
    void test_prepareEpimsIds_returnEmpty_whenEpimsIdsIsAll_ServiceCodeEmpty(String epimsIds) {

        // WHEN
        List<String> response = cut.prepareEpimsIds(epimsIds, "");

        // THEN
        assertNotNull(response);
        assertTrue(response.isEmpty());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ALL", "123,ALL", "ALL,456"})
    void test_prepareEpimsIds_returnEmpty_whenEpimsIdsIsAll_ServiceCodeNull(String epimsIds) {

        // WHEN
        List<String> response = cut.prepareEpimsIds(epimsIds, null);

        // THEN
        assertNotNull(response);
        assertTrue(response.isEmpty());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ALL", "123,ALL", "ALL,456"})
    void test_prepareEpimsIds_throwError_whenEpimsIdsIsAll_ServiceCodeSupplied(String epimsIds) {

        // GIVEN
        String serviceCode = "ANY1";

        // WHEN / THEN
        assertThrows(InvalidRequestException.class, () -> cut.prepareEpimsIds(epimsIds, serviceCode));

    }

    @Test
    void test_prepareEpimsIds_returnsFilteredList() {

        // GIVEN
        String serviceCode = "ANY1";
        String epimsIds = "123, 456 ,=ignored=, 789";

        // WHEN
        List<String> response = cut.prepareEpimsIds(epimsIds, serviceCode);

        // THEN
        assertNotNull(response);
        assertEquals(3, response.size()); // i.e. filtered `=ignored=`
        assertThat(response).contains("123", "456", "789"); // i.e. trimmed values

    }

    @ParameterizedTest
    @ValueSource(strings = {"=bad=", "=bad1=,=bad2="})
    void test_prepareEpimsIds_throwError_whenAllInputInvalid(String epimsIds) {

        // GIVEN
        String serviceCode = null;

        // WHEN / THEN
        assertThrows(InvalidRequestException.class, () -> cut.prepareEpimsIds(epimsIds, serviceCode));

    }


    @ParameterizedTest
    @NullAndEmptySource
    void test_prepareMrdVenueIds_returnEmpty_whenInputNullOrEmpty(String mrdVenueIds) {

        // WHEN
        List<String> response = cut.prepareMrdVenueIds(mrdVenueIds);

        // THEN
        assertNotNull(response);
        assertTrue(response.isEmpty());

    }

    @Test
    void test_prepareMrdVenueIds_returnsFilteredList() {

        // GIVEN
        String mrdVenueIds = "123, 456 ,=ignored=, 789";

        // WHEN
        List<String> response = cut.prepareMrdVenueIds(mrdVenueIds);

        // THEN
        assertNotNull(response);
        assertEquals(3, response.size()); // i.e. filtered `=ignored=`
        assertThat(response).contains("123", "456", "789"); // i.e. trimmed values

    }

    @ParameterizedTest
    @ValueSource(strings = {"=bad=", "=bad1=,=bad2="})
    void test_prepareMrdVenueIds_throwError_whenAllInputInvalid(String mrdVenueIds) {

        // WHEN / THEN
        assertThrows(InvalidRequestException.class, () -> cut.prepareMrdVenueIds(mrdVenueIds));

    }

    @ParameterizedTest
    @NullAndEmptySource
    void test_prepareTypeCodes_returnEmpty_whenInputNullOrEmpty(String typeCodesCsv) {

        // GIVEN
        String exceptionMessage = "ANY1";

        // WHEN
        List<String> response = cut.prepareTypeCodes(typeCodesCsv, exceptionMessage);

        // THEN
        assertNotNull(response);
        assertTrue(response.isEmpty());

    }

    @Test
    void test_prepareTypeCodes_returnsFilteredList() {

        // GIVEN
        String typeCodesCsv = "123, 456 ,=ignored=, 789";
        String exceptionMessage = "ANY1";

        // WHEN
        List<String> response = cut.prepareTypeCodes(typeCodesCsv, exceptionMessage);

        // THEN
        assertNotNull(response);
        assertEquals(3, response.size()); // i.e. filtered `=ignored=`
        assertThat(response).contains("123", "456", "789"); // i.e. trimmed values

    }

    @ParameterizedTest
    @ValueSource(strings = {"=bad=", "=bad1=,=bad2="})
    void test_prepareTypeCodes_throwError_whenAllInputInvalid(String typeCodesCsv) {

        // GIVEN
        String exceptionMessage = "ANY1";

        // WHEN / THEN
        assertThrows(InvalidRequestException.class, () -> cut.prepareTypeCodes(typeCodesCsv, exceptionMessage));

    }

    @Test
    void test_retrieveCourtVenues_callsRepoAndTransformsToResponseFormat() {

        // GIVEN
        CourtVenueRequestParamV2 requestParam = CourtVenueRequestParamV2.builder()
            .mrdVenueIds(List.of("123", "456"))
            .build();
        CourtVenueV2 cv1 = CourtVenueV2.builder().mrdVenueId("cv-1").build();
        CourtVenueV2 cv2 = CourtVenueV2.builder().mrdVenueId("cv-2").build();
        when(courtVenueV2Repository.findAll(org.mockito.ArgumentMatchers.<Specification<CourtVenueV2>>any()))
            .thenReturn(List.of(cv1, cv2));

        // WHEN
        var response = cut.retrieveCourtVenueDetails(requestParam);

        // THEN
        verify(courtVenueV2Repository).findAll(org.mockito.ArgumentMatchers.<Specification<CourtVenueV2>>any());
        assertNotNull(response);
        assertEquals(2, response.size());
        assertEquals(cv1.getMrdVenueId(), response.get(0).getMrdVenueId());
        assertEquals(cv2.getMrdVenueId(), response.get(1).getMrdVenueId());
    }

}
