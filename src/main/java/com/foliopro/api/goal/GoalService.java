package com.foliopro.api.goal;

import com.foliopro.api.goal.GoalDtos.GoalLink;
import com.foliopro.api.goal.GoalDtos.GoalRequest;
import com.foliopro.api.goal.GoalDtos.GoalResponse;
import com.foliopro.api.watchlist.WatchlistMarket;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/** What each user saves for, and which holdings count for it. What they are worth is worked out by the client. */
@Service
public class GoalService {
    private static final int MOST_GOALS = 30;

    private final GoalRepository goalRepository;
    private final GoalLinkRepository goalLinkRepository;

    public GoalService(GoalRepository goalRepository, GoalLinkRepository goalLinkRepository) {
        this.goalRepository = goalRepository;
        this.goalLinkRepository = goalLinkRepository;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> listGoals(Long userId) {
        Map<Long, List<GoalLink>> links = goalLinkRepository.findByUserIdOrderById(userId).stream()
                .collect(Collectors.groupingBy(GoalLinkEntity::getGoalId,
                        Collectors.mapping(link -> new GoalLink(link.getKind(), link.getReference()), Collectors.toList())));
        return goalRepository.findByUserIdOrderByTargetDateAscIdAsc(userId).stream()
                .map(goal -> toResponse(goal, links.getOrDefault(goal.getId(), List.of())))
                .toList();
    }

    @Transactional
    public GoalResponse createGoal(Long userId, GoalRequest request) {
        if (goalRepository.findByUserIdOrderByTargetDateAscIdAsc(userId).size() >= MOST_GOALS) {
            throw new IllegalArgumentException("You can have at most " + MOST_GOALS + " goals");
        }
        return save(new GoalEntity(userId, WatchlistMarket.normalize(request.country())), request);
    }

    @Transactional
    public GoalResponse updateGoal(Long userId, Long id, GoalRequest request) {
        GoalEntity goal = findGoal(userId, id);
        if (!goal.getCountry().equals(WatchlistMarket.normalize(request.country()))) {
            throw new IllegalArgumentException("The country of a goal cannot change");
        }
        return save(goal, request);
    }

    @Transactional
    public void deleteGoal(Long userId, Long id) {
        GoalEntity goal = findGoal(userId, id);
        goalLinkRepository.deleteAllOfGoal(goal.getId());
        goalRepository.delete(goal);
    }

    private GoalResponse save(GoalEntity goal, GoalRequest request) {
        List<GoalLink> links = request.links().stream()
                .map(link -> new GoalLink(link.kind(), link.reference().trim().toUpperCase(Locale.ROOT)))
                .distinct().toList();
        requirePossibleLinks(goal, links);
        goal.change(request.name().trim(), request.targetAmount(), request.targetDate());
        GoalEntity saved = goalRepository.saveAndFlush(goal);
        goalLinkRepository.deleteAllOfGoal(saved.getId());
        goalLinkRepository.saveAll(links.stream()
                .map(link -> new GoalLinkEntity(saved, link.kind(), link.reference())).toList());
        return toResponse(saved, links);
    }

    private void requirePossibleLinks(GoalEntity goal, List<GoalLink> links) {
        if (WatchlistMarket.isUs(goal.getCountry()) && links.stream().anyMatch(link -> link.kind() == GoalLinkKind.FUND)) {
            throw new IllegalArgumentException("Mutual funds can only count for a goal in India");
        }
        goalLinkRepository.findByUserIdOrderById(goal.getUserId()).stream()
                .filter(taken -> !taken.getGoalId().equals(goal.getId()) && taken.getCountry().equals(goal.getCountry()))
                .filter(taken -> links.contains(new GoalLink(taken.getKind(), taken.getReference())))
                .findFirst().ifPresent(taken -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            taken.getReference() + " already counts for another goal");
                });
    }

    private GoalEntity findGoal(Long userId, Long id) {
        return goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Goal not found"));
    }

    private static GoalResponse toResponse(GoalEntity goal, List<GoalLink> links) {
        return new GoalResponse(goal.getId(), goal.getCountry(), goal.getName(), goal.getTargetAmount(),
                goal.getTargetDate(), links);
    }
}
