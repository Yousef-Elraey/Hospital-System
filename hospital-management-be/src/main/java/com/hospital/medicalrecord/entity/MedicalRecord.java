package com.hospital.medicalrecord.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.hospital.common.entity.BaseEntity;
import com.hospital.patient.entity.Patient;
import com.hospital.doctor.entity.Doctor;
import com.hospital.diagnose.entity.Diagnose;
import com.hospital.treatment.entity.Treatment;

@Entity
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class MedicalRecord extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "diagnose_id", referencedColumnName = "id")
    private Diagnose diagnose;
    @ManyToOne
    @JoinColumn(name = "treatment_id", referencedColumnName = "id")
    private Treatment treatment;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", referencedColumnName = "id")
    private Patient patient;
    @ManyToOne
    @JoinColumn(name = "doctor_id", referencedColumnName = "id")
    private Doctor doctor;

    @Override
    public String toString() {
        return "MedicalRecord{" +
                "diagnose='" + diagnose + '\'' +
                ", treatment='" + treatment + '\'' +
                ", patient=" + patient +
                ", doctor=" + doctor +
                "} " + super.toString();
    }
}

