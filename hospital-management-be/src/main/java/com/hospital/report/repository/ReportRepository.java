package com.hospital.report.repository;

import com.hospital.billing.entity.Billing;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Read-only aggregate queries for the reports module. Grouping is done in SQL so the
 * API does not have to load whole tables into memory.
 */
@Repository
@RequiredArgsConstructor
public class ReportRepository {

    private final EntityManager entityManager;

    public long countPatients() {
        return entityManager.createQuery("select count(p) from Patient p", Long.class)
                .getSingleResult();
    }

    public long countDoctors() {
        return entityManager.createQuery("select count(d) from Doctor d", Long.class)
                .getSingleResult();
    }

    public long countAppointments() {
        return entityManager.createQuery("select count(a) from Appointment a", Long.class)
                .getSingleResult();
    }

    public long countPatientsCreatedBetween(LocalDateTime from, LocalDateTime to) {
        return entityManager.createQuery(
                        "select count(p) from Patient p where p.createdAt >= :from and p.createdAt < :to",
                        Long.class)
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
    }

    public long countDoctorsCreatedBetween(LocalDateTime from, LocalDateTime to) {
        return entityManager.createQuery(
                        "select count(d) from Doctor d where d.createdAt >= :from and d.createdAt < :to",
                        Long.class)
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
    }

    public long countAppointmentsCreatedBetween(LocalDateTime from, LocalDateTime to) {
        return entityManager.createQuery(
                        "select count(a) from Appointment a where a.createdAt >= :from and a.createdAt < :to",
                        Long.class)
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
    }

    public long sumBillingBetween(LocalDateTime from, LocalDateTime to) {
        Object result = entityManager.createQuery(
                        "select coalesce(sum(b.amount), 0) from Billing b where b.createdAt >= :from and b.createdAt < :to")
                .setParameter("from", from)
                .setParameter("to", to)
                .getSingleResult();
        return result == null ? 0L : ((Number) result).longValue();
    }

    public List<Object[]> patientRegistrationsSince(LocalDateTime from) {
        return entityManager.createQuery(
                        "select function('date_format', p.createdAt, '%Y-%m'), count(p) " +
                                "from Patient p where p.createdAt >= :from " +
                                "group by function('date_format', p.createdAt, '%Y-%m') " +
                                "order by function('date_format', p.createdAt, '%Y-%m')",
                        Object[].class)
                .setParameter("from", from)
                .getResultList();
    }

    public List<Object[]> patientsByGender() {
        return entityManager.createQuery(
                        "select p.gender, count(p) from Patient p group by p.gender",
                        Object[].class)
                .getResultList();
    }

    public List<Object[]> doctorsBySpeciality() {
        return entityManager.createQuery(
                        "select d.speciality.nameEn, d.speciality.nameAr, count(d) from Doctor d " +
                                "group by d.speciality.id, d.speciality.nameEn, d.speciality.nameAr " +
                                "order by count(d) desc",
                        Object[].class)
                .getResultList();
    }

    public List<Object[]> topDoctorsByAppointments(int limit) {
        return entityManager.createQuery(
                        "select a.doctor.name, count(a) from Appointment a " +
                                "group by a.doctor.id, a.doctor.name order by count(a) desc",
                        Object[].class)
                .setMaxResults(limit)
                .getResultList();
    }

    public List<Object[]> monthlyRevenueSince(LocalDateTime from) {
        return entityManager.createQuery(
                        "select function('date_format', b.createdAt, '%Y-%m'), sum(b.amount) " +
                                "from Billing b where b.createdAt >= :from " +
                                "group by function('date_format', b.createdAt, '%Y-%m') " +
                                "order by function('date_format', b.createdAt, '%Y-%m')",
                        Object[].class)
                .setParameter("from", from)
                .getResultList();
    }

    public List<Object[]> appointmentsByStatus() {
        return entityManager.createQuery(
                        "select s.nameEn, s.nameAr, count(a) from Appointment a join a.status s " +
                                "group by s.id, s.nameEn, s.nameAr order by count(a) desc",
                        Object[].class)
                .getResultList();
    }

    public List<Billing> recentBillings(int limit) {
        return entityManager.createQuery(
                        "select b from Billing b order by b.createdAt desc",
                        Billing.class)
                .setMaxResults(limit)
                .getResultList();
    }
}
