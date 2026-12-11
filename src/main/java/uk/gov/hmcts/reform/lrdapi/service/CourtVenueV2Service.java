package uk.gov.hmcts.reform.lrdapi.service;

import java.util.List;

import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParam;

public interface CourtVenueV2Service {

    List<LrdCourtVenueV2Response> retrieveCourtVenuesByServiceCodeV2(String serviceCode);

}
