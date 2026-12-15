package uk.gov.hmcts.reform.lrdapi.service;

import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;

import java.util.List;

public interface CourtVenueV2Service {
    List<LrdCourtVenueV2Response> retrieveCourtVenuesBySearchStringV2(String searchString, String searchAddressTypes,
                                                                      String searchLanguageCodes,
                                                                      String searchNameTypes, String serviceCode,
                                                                      String locationType,
                                                                      String useMappingCode);

}
