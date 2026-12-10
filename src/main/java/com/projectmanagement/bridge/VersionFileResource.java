// Відповідає за файли версій програмного забезпечення. Успадковує логіку FileResource.
package com.projectmanagement.bridge;

import com.projectmanagement.repository.FileRepository;
import com.projectmanagement.repository.FileRepository.FileType;

public class VersionFileResource extends FileResource {

    public VersionFileResource(
            FileRepository repository,
            FileStorage storage
    ) {

        super(
                repository,
                storage,
                FileType.VERSION_FILE
        );
    }
}