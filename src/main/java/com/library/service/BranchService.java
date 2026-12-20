package com.library.service;

import com.library.exception.EntityNotFoundException;
import com.library.exception.InvalidOperationException;
import com.library.model.Branch;
import com.library.model.BookCopy;
import com.library.repository.Repository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/** Multi-branch support: branch registry and transfer of copies between branches. */
public class BranchService {

    private static final Logger log = LoggerFactory.getLogger(BranchService.class);

    private final Repository<Branch, String> branchRepository;
    private final Repository<BookCopy, String> copyRepository;

    public BranchService(Repository<Branch, String> branchRepository, Repository<BookCopy, String> copyRepository) {
        this.branchRepository = Objects.requireNonNull(branchRepository);
        this.copyRepository = Objects.requireNonNull(copyRepository);
    }

    public Branch addBranch(Branch branch) {
        Objects.requireNonNull(branch, "branch");
        if (branchRepository.existsById(branch.getId())) {
            throw new InvalidOperationException("Branch " + branch.getId() + " already exists");
        }
        branchRepository.save(branch);
        log.info("Added branch {}", branch);
        return branch;
    }

    public Branch getBranch(String branchId) {
        return branchRepository.findById(branchId)
                .orElseThrow(() -> new EntityNotFoundException("Branch", branchId));
    }

    public List<Branch> getAllBranches() {
        return branchRepository.findAll();
    }

    /** Moves an available copy to another branch. */
    public BookCopy transferCopy(String copyId, String targetBranchId) {
        BookCopy copy = copyRepository.findById(copyId)
                .orElseThrow(() -> new EntityNotFoundException("Copy", copyId));
        Branch target = getBranch(targetBranchId);
        String source = copy.getBranchId();
        if (source.equals(target.getId())) {
            throw new InvalidOperationException("Copy " + copyId + " is already at branch " + target.getId());
        }
        try {
            copy.moveTo(target.getId());
        } catch (InvalidOperationException e) {
            log.warn("Transfer of copy {} refused: {}", copyId, e.getMessage());
            throw e;
        }
        log.info("Transferred copy {} from {} to {}", copyId, source, target.getId());
        return copy;
    }
}
