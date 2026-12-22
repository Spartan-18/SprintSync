package com.sprintsync.service;

import com.sprintsync.dto.Dtos.UserDto;
import com.sprintsync.dto.PeerEvaluationDtos.*;
import com.sprintsync.exception.ApiException;
import com.sprintsync.model.*;
import com.sprintsync.repository.PeerEvaluationRepository;
import com.sprintsync.repository.SprintRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PeerEvaluationService {
    private final PeerEvaluationRepository evaluations;
    private final SprintRepository sprints;
    private final AccessService access;

    public MineResponse mine(Long sprintId, User current) {
        Sprint sprint = completedSprint(sprintId);
        requireStudentMember(sprint.getTeam(), current);
        List<PeerEvaluation> mine = evaluations.findBySprintId(sprintId).stream()
                .filter(e -> e.getRater().getId().equals(current.getId())).toList();
        Map<Long, PeerEvaluation> byRatee = new HashMap<>();
        mine.forEach(e -> byRatee.put(e.getRatee().getId(), e));
        List<TeammateRating> teammates = sortedMembers(sprint.getTeam()).stream()
                .filter(m -> !m.getId().equals(current.getId()))
                .map(m -> {
                    PeerEvaluation e = byRatee.get(m.getId());
                    ExistingRating existing = e == null ? null : new ExistingRating(e.getEffort(), e.getQuality(),
                            e.getCommunication(), e.getReliability(), e.getComment());
                    return new TeammateRating(UserDto.from(m), existing);
                }).toList();
        return new MineResponse(sprint.getId(), sprint.getName(), teammates);
    }

    @Transactional
    public MineResponse save(Long sprintId, SaveRequest request, User current) {
        Sprint sprint = completedSprint(sprintId);
        Team team = requireStudentMember(sprint.getTeam(), current);
        if (request == null || request.ratings() == null) throw bad("Ratings are required");
        Map<Long, User> members = new HashMap<>();
        team.getMembers().forEach(member -> members.put(member.getId(), member));
        Set<Long> seen = new HashSet<>();
        for (RatingInput input : request.ratings()) {
            if (input == null || input.rateeId() == null) throw bad("Each rating must identify a teammate");
            if (!seen.add(input.rateeId())) throw bad("A teammate can only appear once in a submission");
            if (input.rateeId().equals(current.getId())) throw bad("You cannot rate yourself");
            if (!members.containsKey(input.rateeId())) throw bad("The selected ratee is not a member of this team");
            validateScore(input.effort(), "Effort");
            validateScore(input.quality(), "Quality");
            validateScore(input.communication(), "Communication");
            validateScore(input.reliability(), "Reliability");
            if (input.comment() != null && input.comment().length() > 500) throw bad("Comment must be 500 characters or fewer");
        }
        User rater = members.get(current.getId());
        for (RatingInput input : request.ratings()) {
            User ratee = members.get(input.rateeId());
            PeerEvaluation evaluation = evaluations.findBySprintIdAndRaterIdAndRateeId(sprintId, rater.getId(), ratee.getId())
                    .orElseGet(() -> PeerEvaluation.builder().sprint(sprint).rater(rater).ratee(ratee).build());
            evaluation.setEffort(input.effort());
            evaluation.setQuality(input.quality());
            evaluation.setCommunication(input.communication());
            evaluation.setReliability(input.reliability());
            evaluation.setComment(input.comment() == null || input.comment().isBlank() ? null : input.comment().trim());
            evaluations.save(evaluation);
        }
        return mine(sprintId, current);
    }

    public SummaryResponse sprintSummary(Long sprintId, User current) {
        Sprint sprint = completedSprint(sprintId);
        Team team = access.requireRead(sprint.getTeam().getId(), current);
        return summary(team, List.of(sprint), evaluations.findBySprintId(sprintId), current);
    }

    public SummaryResponse teamSummary(Long teamId, User current) {
        Team team = access.requireRead(teamId, current);
        List<Sprint> completed = sprints.findByTeamIdOrderByStartDateAsc(teamId).stream()
                .filter(s -> s.getStatus() == SprintStatus.COMPLETED).toList();
        List<PeerEvaluation> records = completed.stream().flatMap(s -> evaluations.findBySprintId(s.getId()).stream()).toList();
        return summary(team, completed, records, current);
    }

    private SummaryResponse summary(Team team, List<Sprint> scopedSprints, List<PeerEvaluation> records, User current) {
        List<User> members = sortedMembers(team);
        boolean faculty = current.getRole() == Role.FACULTY;
        int expectedPerRater = scopedSprints.size() * Math.max(0, members.size() - 1);
        List<RaterSubmission> submission = members.stream().map(member -> {
            int count = (int) records.stream().filter(e -> e.getRater().getId().equals(member.getId()))
                    .map(e -> e.getSprint().getId() + ":" + e.getRatee().getId()).distinct().count();
            return new RaterSubmission(UserDto.from(member), count, expectedPerRater,
                    expectedPerRater > 0 && count >= expectedPerRater);
        }).toList();
        List<MemberAverage> rows = members.stream()
                .filter(member -> faculty || member.getId().equals(current.getId()))
                .map(member -> average(member, records, faculty)).toList();
        int submitted = (int) records.stream().map(e -> e.getSprint().getId() + ":" + e.getRater().getId() + ":" + e.getRatee().getId()).distinct().count();
        return new SummaryResponse(scopedSprints.size() == 1 ? scopedSprints.get(0).getId() : null,
                team.getId(), scopedSprints.size(), submitted,
                scopedSprints.size() * members.size() * Math.max(0, members.size() - 1),
                faculty ? submission : List.of(), rows);
    }

    private MemberAverage average(User member, List<PeerEvaluation> records, boolean faculty) {
        List<PeerEvaluation> received = records.stream().filter(e -> e.getRatee().getId().equals(member.getId())).toList();
        int raters = (int) received.stream().map(e -> e.getRater().getId()).distinct().count();
        Double effort = mean(received, PeerEvaluation::getEffort);
        Double quality = mean(received, PeerEvaluation::getQuality);
        Double communication = mean(received, PeerEvaluation::getCommunication);
        Double reliability = mean(received, PeerEvaluation::getReliability);
        Double overall = effort == null ? null : round((effort + quality + communication + reliability) / 4);
        List<String> comments = !faculty && raters >= 2 ? received.stream().map(PeerEvaluation::getComment)
                .filter(c -> c != null && !c.isBlank()).toList() : List.of();
        List<RatingDetail> details = faculty ? received.stream().map(e -> new RatingDetail(UserDto.from(e.getRater()),
                UserDto.from(e.getRatee()), e.getEffort(), e.getQuality(), e.getCommunication(), e.getReliability(),
                e.getComment(), e.getUpdatedAt())).toList() : List.of();
        return new MemberAverage(UserDto.from(member), effort, quality, communication, reliability, overall,
                overall == null ? null : round(overall * 20), raters, comments, details);
    }

    private Sprint completedSprint(Long sprintId) {
        Sprint sprint = sprints.findById(sprintId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Sprint not found"));
        if (sprint.getStatus() != SprintStatus.COMPLETED) throw bad("Peer review is available only after a sprint is completed");
        return sprint;
    }

    private Team requireStudentMember(Team team, User current) {
        if (current.getRole() != Role.STUDENT) throw new ApiException(HttpStatus.FORBIDDEN, "Only students can submit peer ratings");
        Team readable = access.requireRead(team.getId(), current);
        return readable;
    }

    private static List<User> sortedMembers(Team team) {
        return team.getMembers().stream().sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    private static void validateScore(int score, String name) {
        if (score < 1 || score > 5) throw bad(name + " rating must be between 1 and 5");
    }

    private static ApiException bad(String message) { return new ApiException(HttpStatus.BAD_REQUEST, message); }
    private static Double mean(List<PeerEvaluation> values, java.util.function.ToIntFunction<PeerEvaluation> field) {
        return values.isEmpty() ? null : round(values.stream().mapToInt(field).average().orElse(0));
    }
    private static double round(double value) { return Math.round(value * 100.0) / 100.0; }
}
