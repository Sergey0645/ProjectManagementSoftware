// Відповідає за файлові вкладення завдань. Успадковує загальну логіку роботи з файлами від FileResource.
package com.projectmanagement.bridge;

import com.projectmanagement.repository.FileRepository;
import com.projectmanagement.repository.FileRepository.FileType;

public class AttachmentResource extends FileResource {

    public AttachmentResource(
            FileRepository repository,
            FileStorage storage
    ) {

        super(
                repository,
                storage,
                FileType.ATTACHMENT
        );
    }
}