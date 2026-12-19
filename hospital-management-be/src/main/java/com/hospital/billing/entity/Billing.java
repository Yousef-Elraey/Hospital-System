package com.hospital.billing.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.hospital.common.entity.BaseEntity;
import com.hospital.patient.entity.Patient;

@Entity
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class Billing extends BaseEntity{

    private Long amount;

    @OneToOne
    @JoinColumn(name = "patient_id",referencedColumnName = "id")
    private Patient patient;

    @Override
    public String toString() {
        return "Billing{" +
                "amount=" + amount +
                ", patient=" + patient +
                "} " + super.toString();
    }
}

