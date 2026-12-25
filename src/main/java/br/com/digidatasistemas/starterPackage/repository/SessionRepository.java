package br.com.digidatasistemas.starterPackage.repository;

import br.com.digidatasistemas.starterPackage.model.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionRepository extends JpaRepository<Session, UUID> {

    @Query("""
            select count(s) > 0 from Session s join s.usuario u
            where s.accessId = :accessId and u.cpf = :cpf and s.expiresAt > :now
              and u.ativo = true and u.perfil.ativo = true
            """)
    boolean active(UUID accessId, String cpf, long now);

    @Modifying
    @Query("delete from Session s where s.expiresAt <= :now")
    void deleteExpired(long now);

    // A troca só vence se o hash ainda for o que o cliente apresentou.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Session s set s.accessId = :accessId, s.refreshHash = :newHash
            where s.refreshHash = :oldHash and s.expiresAt > :now
            """)
    int rotate(String oldHash, UUID accessId, String newHash, long now);

    interface Account {
        String getCpf();
        long getExpiry();
    }

    @Query("""
            select u.cpf as cpf, s.expiresAt as expiry from Session s join s.usuario u
            where s.accessId = :accessId and u.ativo = true and u.perfil.ativo = true
            """)
    Optional<Account> findActiveAccount(UUID accessId);

    @Modifying
    @Query("delete from Session s where s.refreshHash = :hash")
    void revoke(String hash);
}
