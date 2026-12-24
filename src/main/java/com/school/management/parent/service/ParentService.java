package com.school.management.parent.service;

import com.school.management.parent.dto.AddParentRequest;
import com.school.management.parent.dto.ChildResponse;
import com.school.management.parent.dto.ParentResponse;

import java.util.List;

public interface ParentService {

    ParentResponse add(Long schoolId, Long studentId, AddParentRequest request);

    List<ParentResponse> parentsOf(Long schoolId, Long studentId);

    void remove(Long schoolId, Long studentId, Long parentUserId);

    // parentUserId = the logged-in parent, taken from the token
    List<ChildResponse> childrenOf(Long schoolId, Long parentUserId);
}
