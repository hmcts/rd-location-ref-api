package uk.gov.hmcts.reform.lrdapi.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.INVALID_ADDRESS_TYPES;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.INVALID_LANGUAGE_CODES;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.INVALID_NAME_TYPES;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.INVALID_SERVICE_CODES;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.INVALID_USE_MAPPING_CODES;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkSpecialCharacters;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.validateSearchString;

@RequestMapping(
    path = "/refdata/location/v2/court-venues"
)
@RestController
@Slf4j
public class LrdCourtVenueV2Controller {

    private static final String DEPRECATED_COURT_TYPE_ID = "Deprecated parameter, please use `service_code` instead.";
    private static final String WARNING_COURT_VENUE_ID = "&#9888; **Note: the `court_venue_id` property returned "
        + "in this response is deprecated and will be removed in a future release. "
        + "Please use `mrd_venue_id` instead.**";

    @Value("${loggingComponentName}")
    private String loggingComponentName;

    @Autowired
    CourtVenueV2Service courtVenueV2Service;

    @Operation(
        summary = "This endpoint will be used for V2 Court Venues search based on partial query.",
        description = "No roles required to access this API<br/><br/>" + WARNING_COURT_VENUE_ID,
        security = {
            @SecurityRequirement(name = "ServiceAuthorization"),
            @SecurityRequirement(name = "Authorization")
        }
    )
    @ApiResponse(
        responseCode = "200",
        description = "Successfully retrieved list of V2 Court Venues for the request provided",
        content = @Content(array = @ArraySchema(schema = @Schema(implementation = LrdCourtVenueV2Response.class)))
    )
    @ApiResponse(responseCode = "400", description = "Bad Request", content = @Content)
    @ApiResponse(responseCode = "401", description = "Forbidden Error: Access denied", content = @Content)
    @ApiResponse(responseCode = "500", description = "Internal Server Error", content = @Content)
    @GetMapping(
        path = "/venue-search",
        produces = APPLICATION_JSON_VALUE
    )
    public ResponseEntity<List<LrdCourtVenueV2Response>> retrieveCourtVenuesBySearchStringV2(
        @RequestParam(value = "search-string")
        @Parameter(name = "search-string",
            description = "Alphabets, Numeric And Special characters(_@.,’&-() ) "
                + "only allowed and String should contain minimum three chars.",
            required = true)
        String searchString,
        @RequestParam(value = "search_name_types", required = false)
        @Parameter(name = "search_name_types",
            description = "SITE / COURT / VENUE expected in comma separated format. ")
        String searchNameTypes,
        @RequestParam(value = "search_address_types", required = false)
        @Parameter(name = "search_address_types",
            description = "Address type codes (e.g. MAILING) in comma separated format.")
        String searchAddressTypes,
        @RequestParam(value = "search_language_codes", required = false)
        @Parameter(name = "search_language_codes",
            description = "Language codes (e.g. EN, CY) in comma separated format. Defaults to EN when not provided.")
        String searchLanguageCodes,
        @RequestParam(value = "service_codes", required = false)
        @Parameter(name = "service_codes",
            description = "Alphabets and Numeric values only allowed in comma separated format")
        String serviceCodes,
        @RequestParam(value = "location_type", required = false)
        @Parameter(name = "location_type", description = "Allowed values include CTSC, NBC, Court, CCBC")
        String locationType,
        @RequestParam(value = "use_mapping_codes", required = false) String useMappingCodes
    ) {
        log.info("{} : Inside retrieveCourtVenuesBySearchStringV2", loggingComponentName);
        searchString = searchString.strip();
        validateSearchString(searchString);

        locationType = StringUtils.stripToNull(locationType);
        if (StringUtils.isNotBlank(locationType)) {
            checkSpecialCharacters(locationType);
        }

        List<String> useMappingCodeList = courtVenueV2Service.prepareTypeCodes(useMappingCodes,
                                                                               INVALID_USE_MAPPING_CODES);

        List<String> serviceCodeList = courtVenueV2Service.prepareServiceCodes(serviceCodes,
                                                                               INVALID_SERVICE_CODES);

        List<String> searchAddressTypesList = courtVenueV2Service.prepareAddressTypes(searchAddressTypes,
                                                                                            INVALID_ADDRESS_TYPES);
        List<String> searchNameTypesList = courtVenueV2Service.prepareNameTypes(searchNameTypes,
                                                                                INVALID_NAME_TYPES);
        List<String> searchLanguageCodesList = courtVenueV2Service.prepareLanguageCodes(searchLanguageCodes,
                                                                                        INVALID_LANGUAGE_CODES);

        var requestParams =  CourtVenueRequestParamV2.builder()
            .searchString(searchString)
            .useMappingCodes(useMappingCodeList)
            .locationType(locationType)
            .serviceCodes(serviceCodeList)
            .searchAddressTypes(searchAddressTypesList)
            .searchLanguageCodes(searchLanguageCodesList)
            .searchNameTypes(searchNameTypesList)
            .build();

        log.info("{} : Calling retrieveCourtVenuesBySearchStringV2", loggingComponentName);

        var lrdCourtVenueResponses = courtVenueV2Service.retrieveCourtVenuesBySearchStringV2(requestParams);

        return ResponseEntity.status(HttpStatus.OK).body(lrdCourtVenueResponses);
    }

}
