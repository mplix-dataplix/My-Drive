package com.example.file_management.dao;
import com.example.file_management.model.FileUpload;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;
import java.util.List;

@Repository
public class FileDAO {

    private static final RowMapper<FileUpload>FILE_MAPPER=(rs,rowNum) -> 
    {
        FileUpload file=new FileUpload();
        file.setUploadId(rs.getLong("upload_id"));
        file.setUserId(rs.getLong("user_id"));
        file.setFileName(rs.getString("file_name"));
        file.setStoredFileName(rs.getString("stored_file_name"));
        file.setFilePath(rs.getString("file_path"));
        file.setRelativePath(rs.getString("relative_path"));
        file.setFileSize(rs.getLong("file_size"));
        file.setFileType(rs.getString("file_type"));
        file.setIpAddress(rs.getString("ip_address"));
        

        file.setFolderId(rs.getString("folder_id"));
        Timestamp uploadTime=rs.getTimestamp("upload_time");
        if (uploadTime!=null) 
        {
            file.setUploadTime(uploadTime.toLocalDateTime());
        }

        return file;
    };

    private final JdbcTemplate jdbcTemplate;

    public FileDAO(JdbcTemplate jdbcTemplate) 
    
    {
        this.jdbcTemplate=jdbcTemplate;
    }

    public int save(FileUpload file) {
        String sql="insert into file_uploads (user_id,file_name,stored_file_name,file_path,relative_path,file_size,file_type,ip_address,folder_id) values (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        return jdbcTemplate.update(sql,file.getUserId(),file.getFileName(),file.getStoredFileName(),file.getFilePath(),file.getRelativePath(),file.getFileSize(),file.getFileType(),file.getIpAddress(),file.getFolderId());
    }

    public List<FileUpload> findByUserId(Long userId) 
    {
        return jdbcTemplate.query("select * from file_uploads where user_id = ? order by upload_time desc",FILE_MAPPER,userId);
    }

    public List<FileUpload> findByFolderIdAndUserId(String folderId,Long userId) {
        return jdbcTemplate.query("select * from file_uploads where folder_id = ? and user_id = ? order by relative_path, file_name",FILE_MAPPER,folderId,userId);
    }

    public FileUpload findByUploadIdAndUserId(Long uploadId,Long userId) {
        List<FileUpload> files=jdbcTemplate.query("select * from file_uploads where upload_id = ? and user_id=?",FILE_MAPPER,uploadId,userId);
        return files.isEmpty()? null:files.get(0);
    }

    public int deleteByUploadIdAndUserId(Long uploadId,Long userId)
    
    {
         return jdbcTemplate.update("delete from file_uploads where upload_id = ? and user_id = ?", uploadId, userId);
    
        }


    public long[] getUsage(Long userId) {
        return jdbcTemplate.queryForObject("select count(*), coalesce(sum(file_size), 0) from file_uploads where user_id = ?",(rs, rowNum) -> new long[]{rs.getLong(1), rs.getLong(2)},userId);
    }
}