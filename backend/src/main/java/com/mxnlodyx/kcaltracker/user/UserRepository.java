package com.mxnlodyx.kcaltracker.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByGoogleSub(String googleSub);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = """
			INSERT INTO users (google_sub, email, display_name, picture_url)
			VALUES (:subject, :email, :name, :picture)
			ON CONFLICT (google_sub) DO UPDATE SET
			    email = EXCLUDED.email,
			    display_name = EXCLUDED.display_name,
			    picture_url = EXCLUDED.picture_url,
			    last_login_at = CURRENT_TIMESTAMP
			""", nativeQuery = true)
	void upsertGoogleUser(@Param("subject") String subject, @Param("email") String email,
			@Param("name") String name, @Param("picture") String picture);
}
