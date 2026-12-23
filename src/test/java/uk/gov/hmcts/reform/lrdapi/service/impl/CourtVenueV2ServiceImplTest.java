package uk.gov.hmcts.reform.lrdapi.service.impl;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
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
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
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

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void test_retrieveCourtVenues_buildsAllPrimaryAndSecondaryPredicates() {
        CriteriaBuilder criteriaBuilder = org.mockito.Mockito.mock(CriteriaBuilder.class);
        CriteriaQuery<CourtVenueV2> criteriaQuery = org.mockito.Mockito.mock(CriteriaQuery.class);
        Root<CourtVenueV2> root = org.mockito.Mockito.mock(Root.class);
        Path<Object> path = org.mockito.Mockito.mock(Path.class);
        Expression<String> upperExpression = org.mockito.Mockito.mock(Expression.class);
        Predicate predicate = org.mockito.Mockito.mock(Predicate.class);

        when(root.get(org.mockito.ArgumentMatchers.anyString())).thenReturn(path);
        when(path.in(org.mockito.ArgumentMatchers.anyCollection())).thenReturn(predicate);
        when(criteriaBuilder.upper(org.mockito.ArgumentMatchers.any(Expression.class)))
            .thenReturn(upperExpression);
        when(upperExpression.in(org.mockito.ArgumentMatchers.anyCollection())).thenReturn(predicate);
        when(criteriaBuilder.and(org.mockito.ArgumentMatchers.any(Predicate[].class))).thenReturn(predicate);
        when(courtVenueV2Repository.findAll(org.mockito.ArgumentMatchers.<Specification<CourtVenueV2>>any()))
            .thenAnswer(invocation -> {
                Specification<CourtVenueV2> specification = invocation.getArgument(0);
                specification.toPredicate(root, criteriaQuery, criteriaBuilder);
                return List.of();
            });

        CourtVenueRequestParamV2 requestParams = CourtVenueRequestParamV2.builder()
            .mrdVenueIds(List.of("MRD-CRT-1"))
            .epimsIds(List.of("123456"))
            .serviceCode("ABC1")
            .regionId(1)
            .clusterId(2)
            .buildingLocationId("MRD-BLD-3")
            .locationType("COURT")
            .filterOpenVenues(true)
            .build();

        assertThat(cut.retrieveCourtVenueDetails(requestParams)).isEmpty();

        verify(root).get("mrdVenueId");
        verify(root).get("epimsId");
        verify(root).get("serviceCode");
        verify(root).get("regionId");
        verify(root).get("clusterId");
        verify(root).get("mrdBuildingLocationId");
        verify(root).get("locationType");
        verify(root).get("courtStatusCode");
        verify(root).fetch("region", JoinType.LEFT);
        verify(path).in(List.of("123456"));
        verify(upperExpression).in(List.of("MRD-CRT-1"));
        verify(criteriaBuilder).equal(org.mockito.ArgumentMatchers.any(Expression.class),
                                      org.mockito.ArgumentMatchers.eq("ABC1"));
        verify(criteriaBuilder).equal(org.mockito.ArgumentMatchers.any(Expression.class),
                                      org.mockito.ArgumentMatchers.eq("1"));
        verify(criteriaBuilder).equal(org.mockito.ArgumentMatchers.any(Expression.class),
                                      org.mockito.ArgumentMatchers.eq("2"));
        verify(criteriaBuilder).equal(upperExpression, "MRD-BLD-3");
        verify(criteriaBuilder).equal(upperExpression, "COURT");
        verify(criteriaBuilder).equal(org.mockito.ArgumentMatchers.any(Expression.class),
                                      org.mockito.ArgumentMatchers.eq("OPEN"));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void test_retrieveCourtVenues_buildsUseMappingCodeExistsSubquery() {
        CriteriaBuilder criteriaBuilder = org.mockito.Mockito.mock(CriteriaBuilder.class);
        CriteriaQuery<CourtVenueV2> criteriaQuery = org.mockito.Mockito.mock(CriteriaQuery.class);
        Root<CourtVenueV2> root = org.mockito.Mockito.mock(Root.class);
        Root<CourtVenueUse> useRoot = org.mockito.Mockito.mock(Root.class);
        Path<Object> path = org.mockito.Mockito.mock(Path.class);
        Expression<String> upperExpression = org.mockito.Mockito.mock(Expression.class);
        Predicate predicate = org.mockito.Mockito.mock(Predicate.class);
        Subquery<Integer> subquery = org.mockito.Mockito.mock(Subquery.class);

        when(root.get(org.mockito.ArgumentMatchers.anyString())).thenReturn(path);
        when(useRoot.get(org.mockito.ArgumentMatchers.anyString())).thenReturn(path);
        when(criteriaQuery.subquery(Integer.class)).thenReturn(subquery);
        when(subquery.from(CourtVenueUse.class)).thenReturn(useRoot);
        when(criteriaBuilder.upper(org.mockito.ArgumentMatchers.any(Expression.class)))
            .thenReturn(upperExpression);
        when(upperExpression.in(org.mockito.ArgumentMatchers.anyCollection())).thenReturn(predicate);
        when(criteriaBuilder.equal(org.mockito.ArgumentMatchers.any(Expression.class),
                                   org.mockito.ArgumentMatchers.any(Expression.class)))
            .thenReturn(predicate);
        when(criteriaBuilder.literal(1)).thenReturn(org.mockito.Mockito.mock(Expression.class));
        when(subquery.select(org.mockito.ArgumentMatchers.any(Expression.class))).thenReturn(subquery);
        when(subquery.where(org.mockito.ArgumentMatchers.any(Predicate[].class))).thenReturn(subquery);
        when(criteriaBuilder.exists(subquery)).thenReturn(predicate);
        when(criteriaBuilder.and(org.mockito.ArgumentMatchers.any(Predicate[].class))).thenReturn(predicate);
        when(courtVenueV2Repository.findAll(org.mockito.ArgumentMatchers.<Specification<CourtVenueV2>>any()))
            .thenAnswer(invocation -> {
                Specification<CourtVenueV2> specification = invocation.getArgument(0);
                specification.toPredicate(root, criteriaQuery, criteriaBuilder);
                return List.of();
            });

        CourtVenueRequestParamV2 requestParams = CourtVenueRequestParamV2.builder()
            .mrdVenueIds(List.of("MRD-CRT-1"))
            .useMappingCodes(List.of("HEARING"))
            .build();

        assertThat(cut.retrieveCourtVenueDetails(requestParams)).isEmpty();

        verify(criteriaQuery).subquery(Integer.class);
        verify(useRoot).get("mrdVenueId");
        verify(useRoot).get("useType");
        verify(criteriaBuilder).exists(subquery);
    }

}
