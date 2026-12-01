package com.example.file_management.service;

import com.example.file_management.dao.FileDAO;
import com.example.file_management.dao.ShareDAO;
import com.example.file_management.dao.UserDAO;
import com.example.file_management.model.FileUpload;
import com.example.file_management.model.Share;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ShareService {

    private final ShareDAO shareDAO;
    private final UserDAO userDAO;
    private final FileDAO fileDAO;
    private final FileService fileService;

    public ShareService(ShareDAO shareDAO,UserDAO userDAO,FileDAO fileDAO,FileService fileService) 
    {
        this.shareDAO=shareDAO;
        this.userDAO=userDAO;
        this.fileDAO=fileDAO;
        this.fileService=fileService;
    }

   
    public String shareFile(Long ownerId,Long recipientId,Long uploadId) {
        String error=checkRecipient(ownerId,recipientId);
        if(error!=null) 
            return error;

        FileUpload file=fileDAO.findByUploadIdAndUserId(uploadId,ownerId);
        if(file==null) 
            return "File not found or access denied";

        if(shareDAO.existsFile(ownerId, recipientId, uploadId)) 
            return "Already shared with that user";

        Share s=new Share();
        s.setOwnerId(ownerId);
        s.setRecipientId(recipientId);
        s.setItemType(Share.FILE);
        s.setUploadId(uploadId);
        s.setSubPath("");
        s.setItemName(file.getFileName());
        return shareDAO.save(s) == 1 ? null: "Could not share file";
    }

        private String checkRecipient(Long ownerId,Long recipientId) {
        if(recipientId==null) 
            return "Choose a user to share with";
        if(recipientId.equals(ownerId)) 
            return "You can't share with yourself";
        if(userDAO.findById(recipientId)==null) 
            return "User not found";
        return null;
    }

    public String shareFolder(Long ownerId,Long recipientId,String folderId,String subPath) {
        String error=checkRecipient(ownerId, recipientId);
        if(error!=null) 
            return error;

        String sub=subPath== null ? "" : subPath;
        String name=fileService.shareableFolderName(folderId,ownerId,sub);
        if(name==null) 
            return "Folder not found or access denied";
        
        if(shareDAO.existsFolder(ownerId,recipientId,folderId,sub)) 
            return "Already shared with that user";

        Share s=new Share();
        s.setOwnerId(ownerId);
        s.setRecipientId(recipientId);
        s.setItemType(Share.FOLDER);
        s.setFolderId(folderId);
        s.setSubPath(sub);
        s.setItemName(name);
        return shareDAO.save(s)== 1 ? null:"Could not share folder";
    }

    public List<Share> received(Long userId) 
    {
         return shareDAO.findReceived(userId);
     }

    public List<Share> sent(Long userId)
     { return shareDAO.findSent(userId);

      }

    public Share findReceived(Long shareId,Long userId) { 
        return shareDAO.findReceivedById(shareId,userId); 
    }

    public boolean revoke(Long shareId, Long ownerId) 
    {
         return shareDAO.deleteByIdAndOwner(shareId,ownerId)== 1; 
        }


}