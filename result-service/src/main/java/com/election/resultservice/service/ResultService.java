package com.election.resultservice.service;

import com.election.resultservice.entity.Result;
import com.election.resultservice.repository.ResultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ResultService {

    private final ResultRepository resultRepository;

    public ResultService(ResultRepository resultRepository) {
        this.resultRepository = resultRepository;
    }

    /**
     * Atomic upsert implementation using DB-level pessimistic locking via ResultRepository.
     * Prevents lost updates under concurrent vote submissions.
     */
    @Transactional
    public synchronized Result updateResult(Long electionId, Long candidateId) {
        Optional<Result> existingOpt = resultRepository.findForUpdateByElectionIdAndCandidateId(electionId, candidateId);

        Result result;
        if (existingOpt.isPresent()) {
            result = existingOpt.get();
            result.setVoteCount(result.getVoteCount() + 1);
        } else {
            result = new Result(electionId, candidateId, 1L);
        }

        return resultRepository.save(result);
    }

    public List<Result> getResultsByElectionId(Long electionId, String role) {
        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new SecurityException("Access denied: ADMIN role required to view election results");
        }
        return resultRepository.findByElectionId(electionId);
    }
}
