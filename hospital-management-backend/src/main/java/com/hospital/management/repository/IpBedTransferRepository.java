package com.hospital.management.repository;

import com.hospital.management.entity.IpBedTransfer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IpBedTransferRepository extends JpaRepository<IpBedTransfer, Long> {
    List<IpBedTransfer> findByIpidOrderByTransferredAtDescIdDesc(String ipid);

    List<IpBedTransfer> findAllByOrderByTransferredAtDescIdDesc();
}
