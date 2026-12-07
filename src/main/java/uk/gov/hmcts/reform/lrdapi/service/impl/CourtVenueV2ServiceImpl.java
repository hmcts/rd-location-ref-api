package uk.gov.hmcts.reform.lrdapi.service.impl;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.InvalidRequestException;
import uk.gov.hmcts.reform.lrdapi.controllers.advice.ResourceNotFoundException;
import uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants;
import uk.gov.hmcts.reform.lrdapi.controllers.response.LrdCourtVenueV2Response;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueAddress;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueContact;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueName;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueRequestParam;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueUse;
import uk.gov.hmcts.reform.lrdapi.domain.CourtVenueV2;
import uk.gov.hmcts.reform.lrdapi.repository.CourtVenueV2Repository;
import uk.gov.hmcts.reform.lrdapi.service.CourtVenueV2Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.ObjectUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.ALPHA_NUMERIC_REGEX;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.MRD_VENUE_ID_REGEX;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID;
import static uk.gov.hmcts.reform.lrdapi.controllers.constants.LocationRefConstants.NO_COURT_VENUES_FOUND_FOR_MRD_VENUE_ID;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkForInvalidIdentifiersAndRemoveFromIdList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.checkIfValidCsvIdentifiersAndReturnList;
import static uk.gov.hmcts.reform.lrdapi.util.ValidationUtils.isListContainsTextIgnoreCase;

@Slf4j
@Service
public class CourtVenueV2ServiceImpl implements CourtVenueV2Service {


    @Autowired
    CourtVenueV2Repository courtVenueV2Repository;

    @Value("${loggingComponentName}")
    private String loggingComponentName;

    @Override
    public List<LrdCourtVenueV2Response> retrieveCourtVenueDetailsV2(String epimsIds, String mrdVenueIds,
                                                                     String serviceCode, Integer regionId,
                                                                     Integer clusterId,
                                                                     String buildingLocationId,
                                                                     boolean epimmsIdWithServiceCodePresent,
                                                                     CourtVenueRequestParam courtVenueRequestParam) {
        List<CourtVenueV2> courtVenues = retrieveV2CourtVenues(
            epimsIds, mrdVenueIds, serviceCode, regionId, clusterId, buildingLocationId,
            epimmsIdWithServiceCodePresent, courtVenueRequestParam);

        List<String> venueIdsToLoadDetails = courtVenues.stream()
            .map(CourtVenueV2::getMrdVenueId)
            .filter(StringUtils::isNotBlank)
            .map(String::toUpperCase)
            .distinct()
            .toList();

        Map<String, CourtVenueV2> venuesWithDetailsByMrdVenueId = venueIdsToLoadDetails.isEmpty() ? Map.of()
            : courtVenueV2Repository.findByMrdVenueIdInWithDetails(venueIdsToLoadDetails).stream()
                .collect(Collectors.toMap(cv -> cv.getMrdVenueId().toUpperCase(), cv -> cv, (a, b) -> a));

        Map<String, String> parentVenueIdsByEpimmsId = getParentVenueIdsByEpimmsId(courtVenues);

        return courtVenues.stream()
            .filter(cv -> StringUtils.isNotBlank(cv.getMrdVenueId()))
            .map(cv -> venuesWithDetailsByMrdVenueId.getOrDefault(cv.getMrdVenueId().toUpperCase(), cv))
            .map(courtVenue -> buildCourtVenueV2Response(courtVenue, parentVenueIdsByEpimmsId))
            .toList();
    }

    protected List<CourtVenueV2> retrieveV2CourtVenues(String epimsIds, String mrdVenueIds, String serviceCode,
                                                        Integer regionId, Integer clusterId,
                                                        String buildingLocationId,
                                                        boolean epimmsIdWithServiceCodePresent,
                                                        CourtVenueRequestParam courtVenueRequestParam) {
        boolean epimsAndServiceCodePresent = epimmsIdWithServiceCodePresent
            || isNotBlank(epimsIds) && isNotBlank(serviceCode);
        List<String> epimsIdList = prepareEpimsIds(epimsIds, epimsAndServiceCodePresent);
        List<String> mrdVenueIdList = prepareMrdVenueIds(mrdVenueIds);
        List<String> useMappingCodes = courtVenueRequestParam == null
            || StringUtils.isBlank(courtVenueRequestParam.getUseMappingCodes())
            ? List.of()
            : Arrays.stream(courtVenueRequestParam.getUseMappingCodes().split(","))
                .map(String::strip)
                .map(code -> code.toUpperCase(Locale.ROOT))
                .toList();
        String locationType = courtVenueRequestParam == null
            ? null : StringUtils.stripToNull(courtVenueRequestParam.getLocationType());

        boolean filterOpenVenues = !isNotBlank(epimsIds) && !isNotBlank(mrdVenueIds)
            && !isNotBlank(serviceCode)
            && (regionId != null || clusterId != null || isNotBlank(buildingLocationId)
                || !useMappingCodes.isEmpty() || isNotBlank(locationType));
        List<CourtVenueV2> courtVenues = courtVenueV2Repository.findAll(buildSpecification(
            epimsIdList, mrdVenueIdList, serviceCode, regionId, clusterId, buildingLocationId,
            filterOpenVenues, useMappingCodes, locationType));

        if (isEmpty(courtVenues)) {
            String message = epimsIdList != null ? NO_COURT_VENUES_FOUND_FOR_FOR_EPIMMS_ID
                : mrdVenueIdList != null ? NO_COURT_VENUES_FOUND_FOR_MRD_VENUE_ID : NO_COURT_VENUES_FOUND;
            String id = epimsIdList != null ? epimsIdList.toString()
                : mrdVenueIdList != null ? mrdVenueIdList.toString() : null;
            handleIfCourtVenuesV2Empty(message, id);
        }
        return courtVenues;
    }

    private List<String> prepareEpimsIds(String epimsIds, boolean epimsIdWithServiceCodePresent) {
        if (!isNotBlank(epimsIds)) {
            return null;
        }
        if (epimsIds.strip().equalsIgnoreCase(LocationRefConstants.ALL)) {
            if (epimsIdWithServiceCodePresent) {
                throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED, epimsIds));
            }
            return null;
        }
        List<String> ids = checkIfValidCsvIdentifiersAndReturnList(epimsIds, EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED);
        if (isListContainsTextIgnoreCase(ids, LocationRefConstants.ALL)) {
            if (epimsIdWithServiceCodePresent) {
                throw new InvalidRequestException(String.format(EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED, epimsIds));
            }
            return null;
        }
        checkForInvalidIdentifiersAndRemoveFromIdList(ids, ALPHA_NUMERIC_REGEX, log, loggingComponentName,
            EXCEPTION_MSG_NO_VALID_EPIM_ID_PASSED);
        return ids;
    }

    private List<String> prepareMrdVenueIds(String mrdVenueIds) {
        if (!isNotBlank(mrdVenueIds)) {
            return null;
        }
        List<String> ids = checkIfValidCsvIdentifiersAndReturnList(
            mrdVenueIds, EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED);
        checkForInvalidIdentifiersAndRemoveFromIdList(ids, MRD_VENUE_ID_REGEX, log, loggingComponentName,
            EXCEPTION_MSG_NO_VALID_MRD_VENUE_ID_PASSED);
        return ids.stream().map(id -> id.toUpperCase(Locale.ROOT)).toList();
    }

    private Specification<CourtVenueV2> buildSpecification(
        List<String> epimsIds, List<String> mrdVenueIds, String serviceCode, Integer regionId, Integer clusterId,
        String buildingLocationId, boolean filterOpenVenues, List<String> useMappingCodes, String locationType
    ) {
        return (root, query, criteriaBuilder) -> {
            query.distinct(true);
            root.fetch("region", JoinType.LEFT);
            root.fetch("cluster", JoinType.LEFT);
            root.fetch("courtStatusRef", JoinType.LEFT);

            List<Predicate> predicates = new ArrayList<>();
            if (epimsIds != null) {
                predicates.add(root.get("epimsId").in(epimsIds));
            }
            if (mrdVenueIds != null) {
                predicates.add(criteriaBuilder.upper(root.get("mrdVenueId")).in(mrdVenueIds));
            }
            if (isNotBlank(serviceCode)) {
                predicates.add(criteriaBuilder.equal(
                    criteriaBuilder.upper(root.get("serviceCode")), serviceCode.strip().toUpperCase(Locale.ROOT)));
            }
            if (regionId != null) {
                predicates.add(criteriaBuilder.equal(root.get("regionId"), regionId.toString()));
            }
            if (clusterId != null) {
                predicates.add(criteriaBuilder.equal(root.get("clusterId"), clusterId.toString()));
            }
            if (isNotBlank(buildingLocationId)) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.upper(root.get("mrdBuildingLocationId")),
                    buildingLocationId.strip().toUpperCase(Locale.ROOT)));
            }
            if (filterOpenVenues || !useMappingCodes.isEmpty()) {
                var courtStatus = criteriaBuilder.coalesce(
                    root.<String>get("courtStatusCode"), root.get("legacyCourtStatus"));
                predicates.add(criteriaBuilder.equal(criteriaBuilder.upper(courtStatus), "OPEN"));
            }
            if (!useMappingCodes.isEmpty()) {
                Subquery<Integer> useMappingSubquery = query.subquery(Integer.class);
                var useMapping = useMappingSubquery.from(CourtVenueUse.class);
                useMappingSubquery.select(criteriaBuilder.literal(1))
                    .where(
                        criteriaBuilder.equal(useMapping.get("mrdVenueId"), root.get("mrdVenueId")),
                        criteriaBuilder.upper(useMapping.get("useType")).in(useMappingCodes)
                    );
                predicates.add(criteriaBuilder.exists(useMappingSubquery));
            }
            if (isNotBlank(locationType)) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.upper(root.get("locationType")),
                    locationType.toUpperCase(Locale.ROOT)));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private void handleIfCourtVenuesV2Empty(String noDataFoundMessage, String id) {
        String message = (isNotBlank(id)) ? String.format(noDataFoundMessage, id) : noDataFoundMessage;
        log.error("{} : {}", loggingComponentName, message);
        throw new ResourceNotFoundException(message);
    }

    private Map<String, String> getParentVenueIdsByEpimmsId(List<CourtVenueV2> courtVenues) {
        List<String> parentEpimmsIds = courtVenues.stream()
            .map(CourtVenueV2::getParentLocation)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .toList();
        if (parentEpimmsIds.isEmpty()) {
            return Map.of();
        }
        return courtVenueV2Repository.findByEpimsIdIn(parentEpimmsIds)
            .stream()
            .filter(cv -> StringUtils.isNotBlank(cv.getEpimsId()) && StringUtils.isNotBlank(cv.getMrdVenueId()))
            .collect(Collectors.toMap(cv -> cv.getEpimsId().toUpperCase(), CourtVenueV2::getMrdVenueId, (a, b) -> a));
    }

    private LrdCourtVenueV2Response buildCourtVenueV2Response(CourtVenueV2 courtVenue,
                                                              Map<String, String> parentVenueIdsByEpimmsId) {
        List<String> courtUse = courtVenue.getUses().stream()
            .map(CourtVenueUse::getUseType)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .sorted()
            .toList();
        if (courtUse.isEmpty()) {
            courtUse = List.of();
        }

        List<LrdCourtVenueV2Response.ReferenceCode> referenceCodes = courtVenue.getReferenceCodes().stream()
            .filter(r -> StringUtils.isNotBlank(r.getType()) && StringUtils.isNotBlank(r.getValue()))
            .map(r -> LrdCourtVenueV2Response.ReferenceCode.builder().type(r.getType()).code(r.getValue()).build())
            .toList();
        if (referenceCodes.isEmpty()) {
            referenceCodes = List.of();
        }

        List<LrdCourtVenueV2Response.Url> urls = courtVenue.getUrls().stream()
            .filter(u -> StringUtils.isNotBlank(u.getType()) && StringUtils.isNotBlank(u.getUrl()))
            .map(u -> LrdCourtVenueV2Response.Url.builder().type(u.getType()).urlValue(u.getUrl()).build())
            .toList();
        if (urls.isEmpty()) {
            urls = List.of();
        }

        var region = courtVenue.getRegion().orElse(null);
        var cluster = courtVenue.getCluster().orElse(null);
        var courtStatus = courtVenue.getCourtStatusRef();

        return LrdCourtVenueV2Response.builder()
            .mrdVenueId(courtVenue.getMrdVenueId())
            .epimsId(courtVenue.getEpimsId())
            .mrdBuildingId(courtVenue.getMrdBuildingLocationId())
            .serviceCode(courtVenue.getServiceCode())
            .courtStatusCode(StringUtils.isNotBlank(courtVenue.getCourtStatusCode())
                ? courtVenue.getCourtStatusCode()
                : StringUtils.isNotBlank(courtVenue.getLegacyCourtStatus())
                    ? courtVenue.getLegacyCourtStatus().toUpperCase(Locale.ROOT) : null)
            .courtStatusDescription(courtStatus != null ? courtStatus.getCourtStatusDesc()
                : StringUtils.isNotBlank(courtVenue.getLegacyCourtStatus())
                    ? courtVenue.getLegacyCourtStatus() : courtVenue.getCourtStatusCode())
            .courtStatusDescriptionCy(courtStatus != null ? courtStatus.getCourtStatusDescCy() : null)
            .openDate(courtVenue.getCourtOpenDate().map(date -> date.toLocalDate().toString()).orElse(null))
            .closedDate(courtVenue.getClosedDate().map(date -> date.toLocalDate().toString()).orElse(null))
            .openForPublic(courtVenue.getOpenForPublic())
            .dxAddress(courtVenue.getDxAddress())
            .regionId(courtVenue.getRegionId())
            .regionName(region != null ? region.getDescription() : null)
            .regionNameCy(region != null ? region.getWelshDescription() : null)
            .clusterId(courtVenue.getClusterId())
            .clusterName(cluster != null ? cluster.getClusterName() : null)
            .clusterNameCy(cluster != null ? cluster.getWelshClusterName() : null)
            .locationType(courtVenue.getLocationType())
            .courtUse(courtUse)
            .parentLocation(courtVenue.getParentLocation())
            .parentVenueId(getParentVenueId(courtVenue.getParentLocation(), parentVenueIdsByEpimmsId))
            .districtRegistryVenueId(courtVenue.getDistrictRegistryVenueId())
            .appealCentreVenueId(courtVenue.getAppealCentreVenueId())
            .referenceCodes(referenceCodes)
            .urls(urls)
            .names(courtVenue.getNames().stream().map(this::toNameResponse).toList())
            .addresses(courtVenue.getAddresses().stream().map(this::toAddressResponse).toList())
            .contacts(courtVenue.getContacts().stream().map(this::toContactResponse).toList())
            .build();
    }

    private String getParentVenueId(String parentLocation, Map<String, String> parentVenueIdsByEpimmsId) {
        if (StringUtils.isBlank(parentLocation)) {
            return null;
        }
        return parentVenueIdsByEpimmsId.get(parentLocation.toUpperCase());
    }

    private LrdCourtVenueV2Response.Name toNameResponse(CourtVenueName name) {
        return LrdCourtVenueV2Response.Name.builder()
            .type(name.getType()).language(name.getLanguage()).nameValue(name.getName()).build();
    }

    private LrdCourtVenueV2Response.Address toAddressResponse(CourtVenueAddress address) {
        return LrdCourtVenueV2Response.Address.builder()
            .type(address.getType()).addressValue(address.getAddress()).postCode(address.getPostCode())
            .uprn(address.getUprn()).language(address.getLanguage()).build();
    }

    private LrdCourtVenueV2Response.Contact toContactResponse(CourtVenueContact contact) {
        return LrdCourtVenueV2Response.Contact.builder()
            .method(contact.getMethod()).type(contact.getType()).value(contact.getValue()).build();
    }
}
