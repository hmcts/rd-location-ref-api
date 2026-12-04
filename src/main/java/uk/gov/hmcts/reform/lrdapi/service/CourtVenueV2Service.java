package uk.gov.hmcts.reform.lrdapi.service;

import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParam;

import java.util.List;

public interface CourtVenueV2Service {
    List<LrdCourtVenueV2Response> retrieveCourtVenueDetailsV2(String epimsIds, String mrdVenueIds,
                                                              String serviceCode, Integer regionId,
                                                              Integer clusterId,
                                                              String buildingLocationId,
                                                              boolean epimmsIdWithServiceCodePresent,
                                                              CourtVenueRequestParam courtVenueRequestParam);
}
