package com.example.file_management.model;

import java.time.LocalDateTime;

public class Share {

    public static final String FILE= "FILE";
    public static final String FOLDER= "FOLDER";

    private Long shareId;
    private Long ownerId;
    private Long recipientId;
    private String itemType;
    private Long uploadId;
    private String folderId;
    private String subPath;
    private String itemName;
    private LocalDateTime sharedAt;
    private String ownerName;     
    private String recipientName;  

    public boolean isFolder() 
    { 
        return FOLDER.equals(itemType);
     }

    public Long getShareId() { 
        return shareId; 
    }
    
    public Long getOwnerId() { 
        return ownerId;
     }
    public Long getRecipientId() { 
        return recipientId;
     }
    public String getItemType()
     {
         return itemType; 
    }
    public Long getUploadId() 
    {
         return uploadId; 
    }
    public String getFolderId()
     {
         return folderId; 
    
        }

    public String getSubPath() 
    {
         return subPath; 
        }
    public String getItemName() 
    {
         return itemName; 
        
        }

    public LocalDateTime getSharedAt() {
         return sharedAt; 
        }
    public String getOwnerName() 
    {
         return ownerName; 
        
    }

    public String getRecipientName() 
    {
         return recipientName; 
        }


    public void setShareId(Long shareId) {
         this.shareId=shareId;
         }
    public void setOwnerId(Long ownerId)
     { 
        this.ownerId=ownerId; 
    }
    public void setRecipientId(Long recipientId)
     {
         this.recipientId=recipientId;
         }
    public void setItemType(String itemType)
     {
         this.itemType=itemType; 
        
        }

    public void setUploadId(Long uploadId) 
    {
         this.uploadId=uploadId; 
        }

    public void setFolderId(String folderId) 
    { 
        this.folderId=folderId; 
    }
    public void setSubPath(String subPath) 
    { 
        this.subPath=subPath; 
    
    }
    
    public void setItemName(String itemName) { 
        this.itemName=itemName; 
    }

    public void setSharedAt(LocalDateTime sharedAt) { 
        this.sharedAt=sharedAt; 
    
    }
    
    public void setOwnerName(String ownerName) 
    {
         this.ownerName=ownerName;
         }
    
    public void setRecipientName(String recipientName) 
    {
         this.recipientName=recipientName;
    }
}