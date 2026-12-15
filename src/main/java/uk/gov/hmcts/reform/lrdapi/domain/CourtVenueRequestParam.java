package uk.gov.hmcts.reform.lrdapi.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Builder
public class CourtVenueRequestParam {

    private String isCaseManagementLocation;
    private String isHearingLocation;
    private String locationType;
    private String isTemporaryLocation;
    private String isNightingaleCourt;
    private String isDistrictRegistry;
    private String isAppealCentre;
    private String mrdBuildingId;
    private String courtStatus;
    private String useMappingCodes;

}
