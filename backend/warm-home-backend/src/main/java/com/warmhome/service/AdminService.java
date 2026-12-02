package com.warmhome.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.warmhome.dto.RoleUpdateRequest;
import com.warmhome.dto.UserStatusUpdateRequest;
import com.warmhome.entity.FosterFamily;
import com.warmhome.entity.FosterOrder;
import com.warmhome.entity.SysUser;
import com.warmhome.entity.Team;
import com.warmhome.entity.UserProfile;
import com.warmhome.mapper.FosterFamilyMapper;
import com.warmhome.mapper.FosterOrderMapper;
import com.warmhome.mapper.SysUserMapper;
import com.warmhome.mapper.TeamMapper;
import com.warmhome.mapper.TeamMemberMapper;
import com.warmhome.mapper.UserProfileMapper;
import com.warmhome.security.UserPrincipal;

@Service
public class AdminService {
	private final SysUserMapper users;
	private final UserProfileMapper profiles;
	private final TeamMapper teams;
	private final TeamMemberMapper teamMembers;
	private final FosterFamilyMapper families;
	private final FosterOrderMapper orders;

	public AdminService(SysUserMapper users, UserProfileMapper profiles, TeamMapper teams,
			TeamMemberMapper teamMembers, FosterFamilyMapper families, FosterOrderMapper orders) {
		this.users = users;
		this.profiles = profiles;
		this.teams = teams;
		this.teamMembers = teamMembers;
		this.families = families;
		this.orders = orders;
	}

	@Transactional public AdminUserView updateRole(Long id, RoleUpdateRequest request, UserPrincipal operator) {
		SysUser user = find(id);
		if (user.getId().equals(operator.userId())) throw new IllegalArgumentException("You cannot change your own administrator role");
		user.setRole(request.role());
		users.updateById(user);
		return view(users.selectById(id), profileOf(id));
	}

	@Transactional public AdminUserView updateStatus(Long id, UserStatusUpdateRequest request, UserPrincipal operator) {
		SysUser user = find(id);
		if (user.getId().equals(operator.userId())) throw new IllegalArgumentException("You cannot change your own account status");
		user.setStatus(request.status());
		users.updateById(user);
		return view(users.selectById(id), profileOf(id));
	}

	/** 管理端用户列表：账号信息 + 实名档案 + 状态/标记。 */
	public List<AdminUserView> listUsers() {
		Map<Long, UserProfile> profileMap = profiles.selectList(null).stream()
				.collect(Collectors.toMap(UserProfile::getUserId, p -> p, (a, b) -> a, HashMap::new));
		return users.selectList(Wrappers.<SysUser>lambdaQuery().orderByDesc(SysUser::getId)).stream()
				.map(u -> view(u, profileMap.get(u.getId())))
				.toList();
	}

	/** 管理端组织（团队）列表：团队信息 + 成员数 + 照护过的宠物数量。 */
	public List<AdminOrgView> listOrganizations() {
		Map<Long, Long> memberCounts = new HashMap<>();
		teamMembers.selectList(null).forEach(m -> memberCounts.merge(m.getTeamId(), 1L, Long::sum));

		Map<Long, List<Long>> familyIdsByOwner = families.selectList(null).stream()
				.collect(Collectors.groupingBy(FosterFamily::getOwnerUserId,
						Collectors.mapping(FosterFamily::getId, Collectors.toList())));
		List<FosterOrder> allOrders = orders.selectList(null);

		Map<Long, Long> caredCounts = new HashMap<>();
		for (Team team : teams.selectList(null)) {
			Set<Long> petIds = new HashSet<>();
			for (Long familyId : familyIdsByOwner.getOrDefault(team.getUserId(), List.of())) {
				for (FosterOrder order : allOrders) {
					if (familyId.equals(order.getFamilyId())) petIds.add(order.getPetId());
				}
			}
			caredCounts.put(team.getId(), (long) petIds.size());
		}

		List<AdminOrgView> result = new ArrayList<>();
		for (Team team : teams.selectList(Wrappers.<Team>lambdaQuery().orderByDesc(Team::getId))) {
			UserProfile owner = profileOf(team.getUserId());
			result.add(new AdminOrgView(team.getId(), team.getUserId(), team.getTeamName(), team.getDescription(),
					team.getContactName(), team.getContactPhone(), Boolean.TRUE.equals(team.getIsPublicWelfare()),
					team.getStatus(), team.getMark(), owner == null ? "" : owner.getName(),
					memberCounts.getOrDefault(team.getId(), 0L), caredCounts.getOrDefault(team.getId(), 0L)));
		}
		return result;
	}

	@Transactional public AdminUserView markUser(Long id, String mark, UserPrincipal operator) {
		SysUser user = find(id);
		// MyBatis-Plus updateById 会忽略 null，清空标记需写入空字符串。
		user.setMark(mark == null ? "" : mark.trim());
		users.updateById(user);
		return view(users.selectById(id), profileOf(id));
	}

	@Transactional public AdminOrgView updateOrganizationStatus(Long id, String status) {
		Team team = findTeam(id);
		team.setStatus(status);
		teams.updateById(team);
		Team updated = teams.selectById(id);
		return orgView(updated, profileOf(updated.getUserId()),
				teamMembers.selectCount(Wrappers.<com.warmhome.entity.TeamMember>lambdaQuery()
						.eq(com.warmhome.entity.TeamMember::getTeamId, id)), 0L);
	}

	@Transactional public AdminOrgView markOrganization(Long id, String mark) {
		Team team = findTeam(id);
		team.setMark(mark == null ? "" : mark.trim());
		teams.updateById(team);
		Team updated = teams.selectById(id);
		return orgView(updated, profileOf(updated.getUserId()),
				teamMembers.selectCount(Wrappers.<com.warmhome.entity.TeamMember>lambdaQuery()
						.eq(com.warmhome.entity.TeamMember::getTeamId, id)), 0L);
	}

	private Team findTeam(Long id) {
		Team team = teams.selectById(id);
		if (team == null) throw new ResourceNotFoundException("Team", id);
		return team;
	}

	private UserProfile profileOf(Long userId) {
		return profiles.selectOne(Wrappers.<UserProfile>lambdaQuery().eq(UserProfile::getUserId, userId));
	}

	private SysUser find(Long id) {
		SysUser user = users.selectById(id);
		if (user == null) throw new ResourceNotFoundException("User", id);
		return user;
	}

	private AdminUserView view(SysUser user, UserProfile profile) {
		return new AdminUserView(user.getId(), user.getUsername(),
				profile == null ? "" : profile.getName(), profile == null ? "" : profile.getGender(),
				profile == null ? "" : profile.getPhone(), profile == null ? "" : profile.getEmail(),
				user.getAccountType(), user.getRole(), user.getStatus(), user.getMark(),
				user.getCreatedAt() == null ? null : user.getCreatedAt().toString());
	}

	private AdminOrgView orgView(Team team, UserProfile owner, Long memberCount, Long caredPetCount) {
		return new AdminOrgView(team.getId(), team.getUserId(), team.getTeamName(), team.getDescription(),
				team.getContactName(), team.getContactPhone(), Boolean.TRUE.equals(team.getIsPublicWelfare()),
				team.getStatus(), team.getMark(), owner == null ? "" : owner.getName(), memberCount, caredPetCount);
	}

	public record AdminUserView(Long id, String username, String name, String gender, String phone, String email,
			String accountType, String role, String status, String mark, String createdAt) { }

	public record AdminOrgView(Long id, Long ownerUserId, String name, String description, String contactName,
			String contactPhone, boolean isPublicWelfare, String status, String mark, String ownerName,
			Long memberCount, Long caredPetCount) { }
}
