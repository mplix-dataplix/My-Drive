package com.example.file_management.service;
import com.example.file_management.dao.FileDAO;
import com.example.file_management.dao.ShareDAO;
import com.example.file_management.model.DriveItem;
import com.example.file_management.model.FileUpload;
import com.example.file_management.model.FolderRow;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class FileService {

    private static final String DEFAULT_FOLDER_NAME= "Uploaded folder";
    private final FileDAO fileDAO;
    private final ShareDAO shareDAO;

    @Value("${file.storage.location:uploads}")
    private String storageLocation;

    public FileService(FileDAO fileDAO, ShareDAO shareDAO) {
        this.fileDAO = fileDAO;
        this.shareDAO = shareDAO;
    }

    public long[] getUsage(Long userId) {
        return fileDAO.getUsage(userId);
    }

    public List<FileUpload> getUserFiles(Long userId) {
        return fileDAO.findByUserId(userId);
    }

  
    public FileUpload uploadToLocation(MultipartFile file, Long userId,String ip,String parentKey,String newFolderId) throws IOException 
    {
        String relativeDir=null;
        String folderId=newFolderId;
        String original=file.getOriginalFilename();
        if(original!=null)
        {
            String normalized=original.replace("\\", "/");
            int slash=normalized.lastIndexOf('/');
            if(slash >= 0) 
                {
                    relativeDir = normalized.substring(0,slash);
                }
        }

        if(parentKey!=null && !parentKey.isBlank())
             {
            int slash=parentKey.indexOf('/');
            folderId=slash < 0 ? parentKey:parentKey.substring(0,slash);
            String subPath=slash < 0 ? "" :parentKey.substring(slash+1);
            List<FileUpload> existing=fileDAO.findByFolderIdAndUserId(folderId,userId);
            if(existing.isEmpty()) 
                {
                    throw new IllegalArgumentException("Folder not found");
                }

            relativeDir=Stream.of(rootName(existing.get(0)),subPath,relativeDir)
                    .filter(s -> s != null && !s.isBlank())
                    .collect(Collectors.joining("/"));
        }
        return store(file,userId,ip,relativeDir,folderId);
    }

    private FileUpload store(MultipartFile multipartFile,Long userId,String ipAddress,String suppliedRelativePath,String folderId) throws IOException
     {
        if(userId==null||userId<=0) 
            throw new IllegalArgumentException("Invalid user");


        if(multipartFile==null||multipartFile.isEmpty()) 
            
            throw new IllegalArgumentException("Select a file");

        String originalName=multipartFile.getOriginalFilename();
        if(originalName==null||originalName.isBlank()) 
            
            throw new IllegalArgumentException("Invalid filename");

        String[] parts=safePath(originalName,"Invalid file path").split("/");
        String fileName=parts[parts.length- 1];
        if(fileName.isBlank()) 
            throw new IllegalArgumentException("Invalid filename");

        String relativeDirectory="";
        if(suppliedRelativePath!=null && !suppliedRelativePath.isBlank()) 
            {
            relativeDirectory=safePath(suppliedRelativePath,"Invalid folder path");
        } 
        else if(parts.length>1)
        {
            relativeDirectory=String.join("/",Arrays.copyOf(parts,parts.length-1));
        }

        int dotIndex=fileName.lastIndexOf('.');
        String extension=dotIndex > 0 ? fileName.substring(dotIndex) : "";
        String storedFileName=UUID.randomUUID() + extension;

        Path userDirectory=userDirectory(userId);
        Path destinationDirectory = relativeDirectory.isBlank()
                ? userDirectory
                : userDirectory.resolve(relativeDirectory).normalize();
        if(!destinationDirectory.startsWith(userDirectory)) 
            throw new IOException("Invalid destination directory");

        Files.createDirectories(destinationDirectory);
        Path destination=destinationDirectory.resolve(storedFileName).normalize();
        if(!destination.startsWith(userDirectory)) 
            throw new IOException("Invalid file destination");

        try(InputStream in=multipartFile.getInputStream()) 
        {
            Files.copy(in,destination,StandardCopyOption.REPLACE_EXISTING);
        }

        FileUpload file=new FileUpload();
        file.setUserId(userId);
        file.setFileName(fileName);
        file.setStoredFileName(storedFileName);
        file.setFilePath(destination.toString());
        file.setRelativePath(relativeDirectory);
        file.setFileSize(multipartFile.getSize());
        file.setFileType(multipartFile.getContentType());
        file.setIpAddress(ipAddress);
        file.setFolderId(folderId);

        try {
            if (fileDAO.save(file) != 1) throw new IOException("File information could not be saved");
        } catch (RuntimeException | IOException e) {
            Files.deleteIfExists(destination);     // don't leave an orphan on disk
            throw e;
        }
        return file;
    }

   
private static String safePath(String raw, String errorMessage) {
        String path=raw.replace("\\", "/");
        if(path.startsWith("/")||path.matches("^[A-Za-z]:.*")) 
            {
            throw new IllegalArgumentException(errorMessage);
        }
        for(String part:path.split("/")) 
            {
            if(part.equals("..")||part.equals(".")) 
                
                throw new IllegalArgumentException(errorMessage);
        }

        return path;
    }

    private Path userDirectory(Long userId) throws IOException 
    {
        Path root=Paths.get(storageLocation).toAbsolutePath().normalize();
        Path dir=root.resolve(String.valueOf(userId)).normalize();
        if(!dir.startsWith(root)) 
            throw new IOException("Invalid storage location");
        return dir;
    }


    public boolean deleteFile(Long uploadId,Long userId) throws IOException 
    {
        FileUpload file=fileDAO.findByUploadIdAndUserId(uploadId,userId);
        if(file==null) 
            {
                return false;
            }

        Path filePath=Paths.get(file.getFilePath()).toAbsolutePath().normalize();
        if(Files.exists(filePath)) 
        {
            Files.delete(filePath);
            removeEmptyParents(filePath.getParent(),userId);
        }
        return fileDAO.deleteByUploadIdAndUserId(uploadId,userId)==1;
    }

    public int deleteFolder(String folderId,Long userId,String subPath) throws IOException 
    {
        int deleted=0;
        for(FileUpload file:filesUnder(folderId,userId,subPath)) 
            {
                if(deleteFile(file.getUploadId(),userId)) 
                    deleted++;
        }
        if(deleted>0) 
            shareDAO.deleteForFolder(userId,folderId,subPath);   
        return deleted;
    }

    private void removeEmptyParents(Path dir,Long userId) throws IOException 
    {
        Path userDirectory=userDirectory(userId);
        while(dir!=null && dir.startsWith(userDirectory) && !dir.equals(userDirectory)) 
            {
                try 
                {
                    Files.delete(dir);            
                } 
                catch(IOException e)
                {
                    break;
                }
            dir=dir.getParent();
        }
    }

    public Resource downloadFile(Long uploadId,Long userId) throws IOException 
    {
        FileUpload file=fileDAO.findByUploadIdAndUserId(uploadId,userId);
        if (file==null) 
            throw new IOException("File not found or access denied");

        Path filePath=Paths.get(file.getFilePath()).toAbsolutePath().normalize();
        if(!Files.isRegularFile(filePath)) 
            {
                throw new IOException("Physical file does not exist");
            }

        Resource resource=new UrlResource(filePath.toUri());
        if(!resource.exists()|| !resource.isReadable()) throw new IOException("File cannot be read");
        {
        return resource;
        }
    }

    public byte[] downloadFolderAsZip(String folderId,Long userId,String subPath) throws IOException 
    {
        String sub=subPath== null ? "" : subPath;
        List<FileUpload> files=filesUnder(folderId,userId,sub);
        if(files.isEmpty())
            {
                 throw new IOException("Folder not found or access denied");
            }

        int cut=sub.lastIndexOf('/')+1;
        try(ByteArrayOutputStream bytes=new ByteArrayOutputStream();
             ZipOutputStream zip=new ZipOutputStream(bytes)) 
        {

            for(FileUpload file:files) 
                {
                Path filePath=Paths.get(file.getFilePath()).toAbsolutePath().normalize();
                if (!Files.isRegularFile(filePath)) 
                    {
                        continue;
                    }

                String dir=sub.isBlank() ? relativePathOf(file) : innerPath(file).substring(cut);
                zip.putNextEntry(new ZipEntry(dir.isEmpty() ? file.getFileName() : dir + "/" + file.getFileName()));
                Files.copy(filePath,zip);
                zip.closeEntry();
            }
            zip.finish();
            return bytes.toByteArray();
        }
    }


    public List<DriveItem> getDriveItems(Long userId) {
        List<DriveItem> items=new ArrayList<>();
        Map<String, List<FileUpload>> folders=new LinkedHashMap<>();

        for(FileUpload file:fileDAO.findByUserId(userId)) {
            if(file.getFolderId()==null) 
                {
                items.add(DriveItem.forFile(file));
            } 
            else 
                {
                folders.computeIfAbsent(file.getFolderId(), id -> new ArrayList<>()).add(file);
            }
        }
        folders.forEach((id, files) -> items.add(buildFolderItem(id,files)));

        items.sort(Comparator.comparing(DriveItem::getUploadTime,Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())));
        return items;
    }

    private DriveItem buildFolderItem(String folderId,List<FileUpload> files) {
        String folderName=folderNameOf(files.get(0));
        long totalSize=0;
        LocalDateTime latest=null;
        for(FileUpload f:files) {
            if(f.getFileSize()!=null) 
                totalSize+=f.getFileSize();
            if(f.getUploadTime()!=null && (latest==null||f.getUploadTime().isAfter(latest))) {
                latest= f.getUploadTime();
            }
        }

        DriveItem item=new DriveItem();
        item.setFolder(true);
        item.setFolderId(folderId);
        item.setName(folderName);
        item.setFileCount(files.size());
        item.setSize(totalSize);
        item.setUploadTime(latest);
        item.setIpAddress(files.get(0).getIpAddress());
        item.setRows(buildFolderRows(folderId,folderName,files));
        return item;
    }

    private List<FolderRow> buildFolderRows(String folderId,String folderName,List<FileUpload> files) 
    {
        List<FileUpload> sorted=new ArrayList<>(files);
        sorted.sort(Comparator
                .comparing((FileUpload f) -> relativePathOf(f).replace('/', '\u0000'))
                .thenComparing(FileUpload::getFileName, String.CASE_INSENSITIVE_ORDER));

        List<FolderRow> rows=new ArrayList<>();
        Map<String, FolderRow> dirs=new LinkedHashMap<>();

        for(FileUpload f:sorted) {
            String rel=relativePathOf(f);
            String[] segs=rel.isEmpty() ? new String[0] : rel.split("/");
            StringBuilder path=new StringBuilder();
            String parentPath= "";

            for(int i= 1;i<segs.length;i++) {      //0-root
                if(i>1) 
                    {
                        path.append('/');
                    }
                path.append(segs[i]);
                String dirPath=path.toString();
                FolderRow dir=dirs.get(dirPath);
                if(dir==null) 
                    {
                    dir=FolderRow.directory(segs[i],keyOf(folderId,dirPath),keyOf(folderId,parentPath), trailOf(folderName,parentPath));
                    dirs.put(dirPath,dir);
                    rows.add(dir);
                }
                dir.accumulate(f);
                parentPath=dirPath;
            }
            rows.add(FolderRow.file(f,keyOf(folderId,parentPath),trailOf(folderName,parentPath)));
        }
        return rows;
    }

    
    private static String keyOf(String folderId,String dirPath) 
    {
        return dirPath.isEmpty() ? folderId:folderId + "/" + dirPath;
    }

    private static String trailOf(String folderName,String dirPath) {
        return dirPath.isEmpty() ? folderName : folderName + " / " + dirPath.replace("/", " / ");
    }

    private static String relativePathOf(FileUpload f) {
        return f.getRelativePath()==null ? "" :f.getRelativePath().replace("\\", "/");
    }

    private static String rootName(FileUpload f) {
        return relativePathOf(f).split("/")[0];
    }
 

    private static String folderNameOf(FileUpload f) {
        String root=rootName(f);
        return root.isBlank() ? DEFAULT_FOLDER_NAME : root;
    }
   
    private static String innerPath(FileUpload f) {
        String rel=relativePathOf(f);
        int i=rel.indexOf('/');
        return i<0 ? "" :rel.substring(i+1);
    }

    public String shareableFolderName(String folderId,Long userId,String subPath) {
        List<FileUpload> files=filesUnder(folderId,userId,subPath);
        if(files.isEmpty())
             return null;
        if(subPath==null||subPath.isBlank()) 
            {
                return folderNameOf(files.get(0));
            }
        return subPath.substring(subPath.lastIndexOf('/')+1);
    }
    private List<FileUpload>filesUnder(String folderId,Long userId,String subPath) {
        List<FileUpload> all=fileDAO.findByFolderIdAndUserId(folderId,userId);
        if(subPath==null||subPath.isBlank()) 
            return all;
        return all.stream()
                .filter(f -> {
                    String inner=innerPath(f);
                    return inner.equals(subPath)||inner.startsWith(subPath + "/");
                })
                .toList();
    }
}