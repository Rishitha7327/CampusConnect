package com.campusconnect.auth.repository;

import java.util.Optional;
import java.util.List;

import com.campusconnect.auth.entity.User;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> findByEmailForUpdate(@Param("email") String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    @Query(
            value = """
                    select u.user_id
                    from users u
                    join roles r on r.role_id = u.role_id
                    join account_statuses s on s.account_status_id = u.account_status_id
                    where r.code = 'ADMIN' and s.code = 'ACTIVE'
                    order by u.user_id
                    """,
            nativeQuery = true)
    List<Long> findActiveAdministratorIds();

    @Query(value = "select code from roles where code = 'ADMIN' for update", nativeQuery = true)
    List<String> lockAdminRoleForBootstrap();

    @Override
    Optional<User> findById(Long userId);

    @Query(
            value = """
                    select u from User u
                    where (:role is null or u.role = :role)
                      and (:accountStatus is null or u.accountStatus = :accountStatus)
                      and (:search is null
                           or locate(lower(:search), lower(u.name)) > 0
                           or locate(lower(:search), lower(u.email)) > 0)
                    """,
            countQuery = """
                    select count(u) from User u
                    where (:role is null or u.role = :role)
                      and (:accountStatus is null or u.accountStatus = :accountStatus)
                      and (:search is null
                           or locate(lower(:search), lower(u.name)) > 0
                           or locate(lower(:search), lower(u.email)) > 0)
                    """)
    Page<User> searchUsers(
            @Param("role") Role role,
            @Param("accountStatus") AccountStatus accountStatus,
            @Param("search") String search,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.userId = :userId")
    Optional<User> findByIdForUpdate(@Param("userId") Long userId);

}
