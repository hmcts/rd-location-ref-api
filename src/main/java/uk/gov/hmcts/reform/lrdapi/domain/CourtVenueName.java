package uk.gov.hmcts.reform.lrdapi.domain;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

@Entity(name = "court_venue_name")
@Table(name = "court_venue_name")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@IdClass(CourtVenueTypeLanguageId.class)
public class CourtVenueName implements Serializable {

    @Id
    @Column(name = "mrd_venue_id")
    private String mrdVenueId;

    @Id
    @Column(name = "court_name_type")
    private String type;

    @Id
    @Column(name = "language_code")
    private String language;

    @Column(name = "name")
    private String name;

}
