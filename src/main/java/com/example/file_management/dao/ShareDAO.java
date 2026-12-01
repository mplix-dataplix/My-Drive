package com.example.file_management.dao;
import com.example.file_management.model.Share;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;
import java.util.List;

@Repository
public class ShareDAO {

    private static final String SELECT=" select s.*, o.username as owner_name, r.username as recipient_name from file_shares s join users o on o.user_id = s.owner_id join users r on r.user_id = s.recipient_id ";

    private static final String ALIVE=" and (s.item_type='FILE' or exists (select 1 from file_uploads f where f.folder_id = s.folder_id and f.user_id = s.owner_id)) ";

    private static final RowMapper<Share> SHARE_MAPPER=(rs,rowNum) -> {
        Share s=new Share();
        s.setShareId(rs.getLong("share_id"));
        s.setOwnerId(rs.getLong("owner_id"));
        s.setRecipientId(rs.getLong("recipient_id"));
        s.setItemType(rs.getString("item_type"));
        s.setUploadId(rs.getObject("upload_id",Long.class));
        s.setFolderId(rs.getString("folder_id"));
        s.setSubPath(rs.getString("sub_path"));
        s.setItemName(rs.getString("item_name"));
        s.setOwnerName(rs.getString("owner_name"));
        s.setRecipientName(rs.getString("recipient_name"));
        Timestamp at=rs.getTimestamp("shared_at");

        if (at!=null) 
            {
                s.setSharedAt(at.toLocalDateTime());
            }
        return s;
    };

    private final JdbcTemplate jdbcTemplate;

    public ShareDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int save(Share s) 
    {
        return jdbcTemplate.update("insert into file_shares (owner_id, recipient_id, item_type, upload_id, folder_id, sub_path, item_name) values (?, ?, ?, ?, ?, ?, ?)",s.getOwnerId(),s.getRecipientId(),s.getItemType(),s.getUploadId(),s.getFolderId(),s.getSubPath(),s.getItemName());
    
    }

    public boolean existsFile(Long ownerId,Long recipientId,Long uploadId) 
    
    {
        Integer n=jdbcTemplate.queryForObject("select count(*) from file_shares where owner_id = ? and recipient_id = ? and upload_id = ?",Integer.class,ownerId,recipientId,uploadId);
        return n!=null&&n>0;
    }

    public boolean existsFolder(Long ownerId,Long recipientId,String folderId,String subPath) {
        Integer n=jdbcTemplate.queryForObject("select count(*) from file_shares where owner_id = ? and recipient_id = ? and folder_id = ? and sub_path = ?",Integer.class,ownerId,recipientId,folderId,subPath);
        return n!=null&&n>0;
    }

    public List<Share> findReceived(Long recipientId)
    
    {
        return jdbcTemplate.query(SELECT + "where s.recipient_id = ?" + ALIVE+"order by s.shared_at desc, s.share_id desc", SHARE_MAPPER, recipientId);
    }

    public List<Share> findSent(Long ownerId)
     {
        return jdbcTemplate.query(SELECT + "where s.owner_id = ?" + ALIVE+ "order by s.shared_at desc, s.share_id desc", SHARE_MAPPER, ownerId);
    }

    public Share findReceivedById(Long shareId,Long recipientId) {
        List<Share> list=jdbcTemplate.query(SELECT+ "where s.share_id = ? and s.recipient_id = ?" + ALIVE,SHARE_MAPPER,shareId,   recipientId);
        return list.isEmpty()?null:list.get(0);
    }

    public int deleteByIdAndOwner(Long shareId,Long ownerId) {
        return jdbcTemplate.update("delete from file_shares where share_id = ? and owner_id = ?",shareId,ownerId);
    }

    public int deleteForFolder(Long ownerId,String folderId,String subPath)
     {
        if(subPath==null||subPath.isBlank()) 
        {
            return jdbcTemplate.update("delete from file_shares where owner_id = ? and folder_id = ?", ownerId, folderId);
        }
        String prefix=subPath+ "/";
        return jdbcTemplate.update("delete from file_shares where owner_id = ? and folder_id = ? and (sub_path = ? or substr(sub_path, 1, ?) = ?)",ownerId,folderId,subPath,prefix.length(),prefix);
    }
}