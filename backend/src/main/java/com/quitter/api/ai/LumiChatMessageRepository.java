package com.quitter.api.ai;

import com.quitter.api.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LumiChatMessageRepository extends JpaRepository<LumiChatMessage, Long> {
    List<LumiChatMessage> findTop30ByUserOrderByCreatedAtDesc(AppUser user);
}
