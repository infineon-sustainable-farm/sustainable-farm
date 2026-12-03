package com.infineonbit.sustainablefarm.modules.producttransformation.operator.repository;

import com.infineonbit.sustainablefarm.modules.producttransformation.operator.model.Operator;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for Operator entity
 * Personnel data - Supporting Entity
 *
 * <p>The name belongs to the person of the staff referential; the status queries filter in
 * {@code OperatorServiceImpl}, which also fills the name.</p>
 *
 * @author Abdoul Ben Fatao SANON
 * @version 1.0.0
 */
@Repository
public interface OperatorRepository extends JpaRepository<Operator, Long> {

    /** The Operator of a business code, shown as {@code operatorId}. */
    Optional<Operator> findByOperatorId(String operatorId);

    /** Whether a Operator has this business code. */
    boolean existsByOperatorId(String operatorId);

    /** Deletes the row of a business code, with what it cascades to. */
    void deleteByOperatorId(String operatorId);


    /**
     * Find operators by role
     */
    List<Operator> findByRole(Role role);

    /**
     * Whether a person already holds a product transformation operator role
     */
    boolean existsByPersonId(Long personId);

    /** The operator record of a person of the staff referential, if it holds one. */
    Optional<Operator> findByPersonId(Long personId);

    /**
     * Find operators by certification
     */
    @Query("SELECT o FROM Operator o WHERE o.certifications LIKE %:certification%")
    List<Operator> findByCertification(@Param("certification") String certification);

    /**
     * Check if operator has specific role
     */
    @Query("SELECT CASE WHEN COUNT(o) > 0 THEN true ELSE false END FROM Operator o WHERE o.operatorId = :id AND o.role = :role")
    boolean hasRole(@Param("id") String operatorId, @Param("role") Role role);
}
