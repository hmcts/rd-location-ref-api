package uk.gov.hmcts.reform.lrdapi.domain;


import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class CourtVenueTypeId implements Serializable {
    private String mrdVenueId;
    private String type;
}
