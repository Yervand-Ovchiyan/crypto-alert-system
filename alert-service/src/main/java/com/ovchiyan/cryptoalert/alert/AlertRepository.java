package com.ovchiyan.cryptoalert.alert;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findBySymbolAndStateIn(String symbol, Collection<AlertState> states);
}
