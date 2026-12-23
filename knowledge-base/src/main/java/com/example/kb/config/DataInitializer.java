package com.example.kb.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.common.enums.RoleEnum;
import com.example.kb.common.enums.VisibilityEnum;
import com.example.kb.entity.Space;
import com.example.kb.entity.SpaceMember;
import com.example.kb.entity.User;
import com.example.kb.mapper.SpaceMapper;
import com.example.kb.mapper.SpaceMemberMapper;
import com.example.kb.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name="app.init-data", havingValue="true")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final SpaceMapper spaceMapper;
    private final SpaceMemberMapper spaceMemberMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Long adminId = ensureUser("admin", "123", "系统管理员", RoleEnum.ADMIN.name());
        Long ownerId = ensureUser("owner", "123", "空间管理员", RoleEnum.OWNER.name());
        Long memberId = ensureUser("member", "123", "普通成员", RoleEnum.MEMBER.name());

        Long publicSpaceId = ensureSpace("企业公共知识库", "全公司共享的制度、方案、经验文档", VisibilityEnum.PUBLIC.getCode(), ownerId);
        Long privateSpaceId = ensureSpace("产品部私有空间", "产品部内部文档，仅成员可见", VisibilityEnum.PRIVATE.getCode(), ownerId);

        ensureMember(publicSpaceId, memberId);
        ensureMember(privateSpaceId, memberId);
        log.info("演示数据初始化完成");
    }

    private Long ensureUser(String username, String rawPwd, String realName, String role) {
        User existing = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (existing != null) {
            existing.setPassword(passwordEncoder.encode(rawPwd));
            existing.setRealName(realName);
            existing.setRole(role);
            existing.setStatus(1);
            userMapper.updateById(existing);
            return existing.getId();
        }
        User u = new User();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(rawPwd));
        u.setRealName(realName);
        u.setRole(role);
        u.setStatus(1);
        userMapper.insert(u);
        return u.getId();
    }

    private Long ensureSpace(String name, String desc, int visibility, Long ownerId) {
        Space existing = spaceMapper.selectOne(new LambdaQueryWrapper<Space>().eq(Space::getName, name));
        if (existing != null) {
            return existing.getId();
        }
        Space s = new Space();
        s.setName(name);
        s.setDescription(desc);
        s.setVisibility(visibility);
        s.setOwnerId(ownerId);
        spaceMapper.insert(s);
        return s.getId();
    }

    private void ensureMember(Long spaceId, Long userId) {
        Long count = spaceMemberMapper.selectCount(
                new LambdaQueryWrapper<SpaceMember>()
                        .eq(SpaceMember::getSpaceId, spaceId)
                        .eq(SpaceMember::getUserId, userId));
        if (count != null && count > 0) {
            return;
        }
        SpaceMember m = new SpaceMember();
        m.setSpaceId(spaceId);
        m.setUserId(userId);
        spaceMemberMapper.insert(m);
    }
}