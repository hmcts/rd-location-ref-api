package uk.gov.hmcts.reform.lrdapi.service;

import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParam;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParamV2;

import java.util.List;

public interface CourtVenueV2Service {

    List<String> prepareEpimsIds(String epimsIds, String serviceCode);

    List<String> prepareMrdVenueIds(String mrdVenueIds);

    List<String> prepareTypeCodes(String typeCodesCsv, String exceptionMessage);

    List<LrdCourtVenueV2Response> retrieveCourtVenueDetails(CourtVenueRequestParamV2 requestParams);

}
