package uk.gov.hmcts.reform.lrdapi.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;
import uk.gov.hmcts.reform.lrdapi.util.MappingUtils;

import java.util.List;
import java.util.function.BooleanSupplier;

import static org.apache.commons.lang3.ObjectUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Slf4j
@Service
public class CourtVenueV2ServiceImpl implements CourtVenueV2Service {


    private final CourtVenueV2Repository courtVenueV2Repository;

    private final String loggingComponentName;

    @Autowired
    public CourtVenueV2ServiceImpl(CourtVenueV2Repository courtVenueV2Repository,
                                   @Value("${loggingComponentName}")
                                   String loggingComponentName) {
        this.courtVenueV2Repository = courtVenueV2Repository;
        this.loggingComponentName = loggingComponentName;
    }

    @Override
    public List<LrdCourtVenueV2Response> retrieveCourtVenuesByServiceCodeV2(String trimmedServiceCode) {

        String serviceCodeIgnoreCase = trimmedServiceCode.toUpperCase();

        log.info("{} : Obtaining court venues v2 for service code: {}", loggingComponentName, trimmedServiceCode);

        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findByServiceCode(serviceCodeIgnoreCase);

        handleIfCourtVenuesEmpty(
            () -> isEmpty(courtVenues),
            "No court venues found for the given service code " + trimmedServiceCode,
            trimmedServiceCode
        );

        return courtVenues.stream()
            .map(MappingUtils::buildCourtVenueV2Response)
            .toList();
    }


    private void handleIfCourtVenuesEmpty(BooleanSupplier courtVenueResponseVerifier,
                                          String noDataFoundMessage,
                                          String id) {
        if (courtVenueResponseVerifier.getAsBoolean()) {
            noDataFoundMessage = (isNotBlank(id)) ? String.format(noDataFoundMessage, id) : noDataFoundMessage;
            log.error("{} : {}", loggingComponentName, noDataFoundMessage);
            throw new ResourceNotFoundException(noDataFoundMessage);
        }
    }
}
