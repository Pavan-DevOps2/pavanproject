package com.hospital.management.repository;

import com.hospital.management.dto.IpDischargeWorklistItemResponse;
import com.hospital.management.entity.IpDischargeSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IpDischargeSummaryRepository extends JpaRepository<IpDischargeSummary, Long> {
    List<IpDischargeSummary> findByIpidIn(Collection<String> ipids);
    @Query("select max(d.summaryCode) from IpDischargeSummary d where d.summaryCode like concat(:prefix, '%')")
    Optional<String> findMaxSummaryCodeByPrefix(@Param("prefix") String prefix);

    boolean existsBySummaryCode(String summaryCode);

    @Query("""
        select d from IpDischargeSummary d
        join fetch d.ipAdmission a
        join fetch a.patient p
        where upper(d.ipid) = upper(:ipid)
        """)
    Optional<IpDischargeSummary> findByIpidWithAdmission(@Param("ipid") String ipid);

    @Query("""
        select d from IpDischargeSummary d
        join fetch d.ipAdmission a
        join fetch a.patient p
        where (:query is null or trim(:query) = ''
               or lower(d.summaryCode) like lower(concat('%', :query, '%'))
               or lower(d.ipid) like lower(concat('%', :query, '%'))
               or lower(d.pmrn) like lower(concat('%', :query, '%'))
               or lower(p.firstName) like lower(concat('%', :query, '%'))
               or lower(p.lastName) like lower(concat('%', :query, '%'))
               or lower(a.doctor) like lower(concat('%', :query, '%')))
          and (:status is null or upper(:status) = 'ALL' or upper(d.status) = upper(:status))
        order by d.updatedAt desc, d.id desc
        """)
    List<IpDischargeSummary> search(
        @Param("query") String query,
        @Param("status") String status
    );

    @Query(
        value = """
            select new com.hospital.management.dto.IpDischargeWorklistItemResponse(
                a.id,
                a.ipid,
                a.pmrn,
                trim(concat(
                    case when p.title is not null and trim(p.title) <> '' then concat(trim(p.title), ' ') else '' end,
                    coalesce(p.firstName, ''),
                    case when p.middleName is not null and trim(p.middleName) <> '' then concat(' ', trim(p.middleName)) else '' end,
                    case when p.lastName is not null and trim(p.lastName) <> '' then concat(' ', trim(p.lastName)) else '' end
                )),
                a.wardName,
                a.bedNumber,
                a.doctor,
                a.specialization,
                a.admitDateTime,
                a.dischargeDateTime,
                a.status,
                d.summaryCode,
                coalesce(d.status, 'NOT_STARTED')
            )
            from IpAdmission a
            join a.patient p
            left join IpDischargeSummary d on d.ipAdmission = a
            where a.status in ('ADMITTED', 'DISCHARGED')
              and (:admissionStatus = 'ALL' or upper(a.status) = :admissionStatus)
              and (:summaryStatus = 'ALL' or coalesce(upper(d.status), 'NOT_STARTED') = :summaryStatus)
              and (:fromDateTime is null or coalesce(a.dischargeDateTime, a.admitDateTime) >= :fromDateTime)
              and (:toDateExclusive is null or coalesce(a.dischargeDateTime, a.admitDateTime) < :toDateExclusive)
              and (:queryPattern is null
                   or lower(a.ipid) like :queryPattern
                   or lower(a.pmrn) like :queryPattern
                   or lower(concat(coalesce(p.firstName, ''), ' ', coalesce(p.lastName, ''))) like :queryPattern
                   or lower(p.firstName) like :queryPattern
                   or lower(coalesce(p.middleName, '')) like :queryPattern
                   or lower(p.lastName) like :queryPattern
                   or lower(a.doctor) like :queryPattern
                   or lower(coalesce(a.mobileNumber, '')) like :queryPattern
                   or lower(coalesce(p.mobileNumber, '')) like :queryPattern
                   or lower(coalesce(d.summaryCode, '')) like :queryPattern)
            order by
              case when upper(a.status) = 'ADMITTED' then 0 else 1 end asc,
              coalesce(a.dischargeDateTime, a.admitDateTime) desc,
              a.id desc
            """,
        countQuery = """
            select count(a.id)
            from IpAdmission a
            join a.patient p
            left join IpDischargeSummary d on d.ipAdmission = a
            where a.status in ('ADMITTED', 'DISCHARGED')
              and (:admissionStatus = 'ALL' or upper(a.status) = :admissionStatus)
              and (:summaryStatus = 'ALL' or coalesce(upper(d.status), 'NOT_STARTED') = :summaryStatus)
              and (:fromDateTime is null or coalesce(a.dischargeDateTime, a.admitDateTime) >= :fromDateTime)
              and (:toDateExclusive is null or coalesce(a.dischargeDateTime, a.admitDateTime) < :toDateExclusive)
              and (:queryPattern is null
                   or lower(a.ipid) like :queryPattern
                   or lower(a.pmrn) like :queryPattern
                   or lower(concat(coalesce(p.firstName, ''), ' ', coalesce(p.lastName, ''))) like :queryPattern
                   or lower(p.firstName) like :queryPattern
                   or lower(coalesce(p.middleName, '')) like :queryPattern
                   or lower(p.lastName) like :queryPattern
                   or lower(a.doctor) like :queryPattern
                   or lower(coalesce(a.mobileNumber, '')) like :queryPattern
                   or lower(coalesce(p.mobileNumber, '')) like :queryPattern
                   or lower(coalesce(d.summaryCode, '')) like :queryPattern)
            """
    )
    Page<IpDischargeWorklistItemResponse> searchWorklist(
        @Param("queryPattern") String queryPattern,
        @Param("admissionStatus") String admissionStatus,
        @Param("summaryStatus") String summaryStatus,
        @Param("fromDateTime") LocalDateTime fromDateTime,
        @Param("toDateExclusive") LocalDateTime toDateExclusive,
        Pageable pageable
    );
}
