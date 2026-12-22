package uk.gov.hmcts.reform.lrdapi.service;

import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParamV2;

import java.util.List;

public interface CourtVenueV2Service {

    List<String> prepareTypeCodes(String typeCodesCsv, String exceptionMessage);

    List<String> prepareServiceCodes(String typeCodesCsv, String exceptionMessage);

    List<String> prepareAddressTypes(String typeCodesCsv, String exceptionMessage);

    List<String> prepareNameTypes(String typeCodesCsv, String exceptionMessage);

    List<String> prepareLanguageCodes(String typeCodesCsv, String exceptionMessage);

    List<LrdCourtVenueV2Response> retrieveCourtVenuesBySearchStringV2(CourtVenueRequestParamV2 params);

}
