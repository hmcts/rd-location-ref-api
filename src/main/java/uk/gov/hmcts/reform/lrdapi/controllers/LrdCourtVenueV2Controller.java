package uk.gov.hmcts.reform.lrdapi.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParamV2;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EPIMS_ID_WITH_SERVICE_CODE;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.INVALID_USE_MAPPING_CODES;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ONLY_ONE_PARAM_REQUIRED_COURT_VENUE_V2;
import static uk.gov.hmcts.reform.lrdapi.service.impl.CourtVenueServiceImpl.validateServiceCode;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkBothValuesPresent;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkIfMultipleValuePresentForVenue;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkSpecialCharacters;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.validateMrdBuildingLocationId;

@RequestMapping(
    path = "/refdata/location/v2/court-venues"
)
@RestController
@Slf4j
public class LrdCourtVenueV2Controller {

    @Value("${loggingComponentName}")
    private String loggingComponentName;

    private final CourtVenueV2Service courtVenueV2Service;

    @Autowired
    public LrdCourtVenueV2Controller(CourtVenueV2Service courtVenueV2Service) {
        this.courtVenueV2Service = courtVenueV2Service;
    }

    @Operation(
        summary = "This API will retrieve Court Venues in the V2 response format",
        description = "No roles required to access this API",
        security = {
            @SecurityRequirement(name = "ServiceAuthorization"),
            @SecurityRequirement(name = "Authorization")
        }
    )
    @ApiResponse(
        responseCode = "200",
        description = "Successfully retrieved list of Court Venues for the request provided",
        content = @Content(array = @ArraySchema(schema = @Schema(implementation = LrdCourtVenueV2Response.class)))
    )
    @ApiResponse(
        responseCode = "400",
        description = "Bad Request",
        content = @Content
    )
    @ApiResponse(
        responseCode = "401",
        description = "Forbidden Error: Access denied",
        content = @Content
    )
    @ApiResponse(
        responseCode = "500",
        description = "Internal Server Error",
        content = @Content
    )
    @GetMapping(
        produces = APPLICATION_JSON_VALUE
    )
    public ResponseEntity<List<LrdCourtVenueV2Response>> retrieveCourtVenues(
        // primary search parameters
        @RequestParam(value = "mrd_venue_ids", required = false) String mrdVenueIds,
        @RequestParam(value = "epims_ids", required = false) String epimsIds,
        @RequestParam(value = "service_code", required = false) String serviceCode,
        @RequestParam(value = "region_id", required = false) Integer regionId,
        @RequestParam(value = "cluster_id", required = false) Integer clusterId,
        @RequestParam(value = "mrd_building_location_id", required = false) String mrdBuildingLocationId,
        // secondary search parameters
        @RequestParam(value = "use_mapping_codes", required = false) String useMappingCodes,
        @RequestParam(value = "location_type", required = false) String locationType) {

        log.debug("{} : Inside retrieveCourtVenues V2", loggingComponentName);

        // validate primary search parameter combination is correct
        if (checkBothValuesPresent(epimsIds, serviceCode)) {
            checkIfMultipleValuePresentForVenue(ONLY_ONE_PARAM_REQUIRED_COURT_VENUE_V2,
                                                EPIMS_ID_WITH_SERVICE_CODE,
                                                mrdVenueIds, String.valueOf(regionId), String.valueOf(clusterId),
                                                mrdBuildingLocationId);
        } else {
            checkIfMultipleValuePresentForVenue(ONLY_ONE_PARAM_REQUIRED_COURT_VENUE_V2, epimsIds,
                                                mrdVenueIds, serviceCode,
                                                String.valueOf(regionId), String.valueOf(clusterId),
                                                mrdBuildingLocationId);
        }

        locationType = StringUtils.stripToNull(locationType);

        // toggle filterOpenVenues based on presence of epims_id or mrd_venue_id parameters
        boolean filterOpenVenues = (StringUtils.isBlank(epimsIds) && StringUtils.isBlank(mrdVenueIds));

        // validate the request parameters
        List<String> epimsIdList = courtVenueV2Service.prepareEpimsIds(epimsIds, serviceCode);
        String trimmedServiceCode = StringUtils.isNotEmpty(serviceCode) ? validateServiceCode(serviceCode) : null;
        List<String> mrdVenueIdList = courtVenueV2Service.prepareMrdVenueIds(mrdVenueIds);
        List<String> useMappingCodeList = courtVenueV2Service.prepareTypeCodes(useMappingCodes,
                                                                               INVALID_USE_MAPPING_CODES);
        validateMrdBuildingLocationId(mrdBuildingLocationId);

        if (locationType != null) {
            checkSpecialCharacters(locationType);
        }

        var requestParams =  CourtVenueRequestParamV2.builder()
            .epimsIds(epimsIdList)
            .mrdVenueIds(mrdVenueIdList)
            .serviceCode(trimmedServiceCode)
            .regionId(regionId)
            .clusterId(clusterId)
            .buildingLocationId(mrdBuildingLocationId)
            .useMappingCodes(useMappingCodeList)
            .locationType(locationType)
            .filterOpenVenues(filterOpenVenues)
            .build();

        log.debug("{} : Calling retrieveCourtVenues V2", loggingComponentName);

        var lrdCourtVenueResponses = courtVenueV2Service.retrieveCourtVenueDetails(requestParams);

        return ResponseEntity.status(HttpStatus.OK).body(lrdCourtVenueResponses);

    }

}
