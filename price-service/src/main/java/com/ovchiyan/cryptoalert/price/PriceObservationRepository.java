package com.ovchiyan.cryptoalert.price;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PriceObservationRepository extends JpaRepository<PriceObservation, Long> {

    Optional<PriceObservation> findFirstBySymbolOrderByObservedAtDesc(String symbol);

    List<PriceObservation> findBySymbolAndObservedAtGreaterThanEqualOrderByObservedAtAsc(String symbol, Instant since);

    @Query("select max(p.price) from PriceObservation p where p.symbol = :symbol and p.observedAt >= :since")
    BigDecimal findHighestPriceSince(@Param("symbol") String symbol, @Param("since") Instant since);

    @Modifying
    @Query("delete from PriceObservation p where p.observedAt < :cutoff")
    int deleteObservedBefore(@Param("cutoff") Instant cutoff);
}
