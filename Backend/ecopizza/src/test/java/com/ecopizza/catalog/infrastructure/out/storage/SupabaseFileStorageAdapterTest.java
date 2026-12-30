package com.ecopizza.catalog.infrastructure.out.storage;

import com.ecopizza.shared.exception.FileUploadException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests Unitarios: SupabaseFileStorageAdapter")
class SupabaseFileStorageAdapterTest {

    @Test
    @DisplayName("resolveThumbnailUrl inserta /thumbs/ en URLs públicas de Supabase Storage y rutas /uploads/")
    void resolveThumbnailUrl_insertsThumbsSegment() {
        SupabaseFileStorageAdapter adapter = new SupabaseFileStorageAdapter();

        String supabaseUrl = "https://abcxyz.supabase.co/storage/v1/object/public/ecopizza-uploads/pizzas/foto.webp";
        assertEquals(
                "https://abcxyz.supabase.co/storage/v1/object/public/ecopizza-uploads/pizzas/thumbs/foto.webp",
                adapter.resolveThumbnailUrl(supabaseUrl)
        );

        String alreadyThumb = "https://abcxyz.supabase.co/storage/v1/object/public/ecopizza-uploads/pizzas/thumbs/foto.webp";
        assertEquals(alreadyThumb, adapter.resolveThumbnailUrl(alreadyThumb));

        assertEquals("/uploads/extras/thumbs/bebida.jpg", adapter.resolveThumbnailUrl("/uploads/extras/bebida.jpg"));
    }

    @Test
    @DisplayName("storeImageWithThumbnail lanza FileUploadException si falta SUPABASE_URL o SUPABASE_SERVICE_ROLE_KEY")
    void storeImageWithThumbnail_throwsWhenUnconfigured() {
        SupabaseFileStorageAdapter adapter = new SupabaseFileStorageAdapter();
        ReflectionTestUtils.setField(adapter, "supabaseUrl", "");
        ReflectionTestUtils.setField(adapter, "serviceKey", "");

        byte[] content = new byte[]{1, 2, 3};
        assertThrows(FileUploadException.class,
                () -> adapter.storeImageWithThumbnail(content, "pizza.jpg", "image/jpeg", "pizzas"));
        assertFalse(adapter.deleteFileAndThumbnail("https://abc.supabase.co/storage/v1/object/public/ecopizza-uploads/pizzas/a.jpg"));
    }

    @Test
    @DisplayName("isLegacyJwtKey distingue claves sb_secret_ de claves JWT legacy eyJ...")
    void isLegacyJwtKey_distinguishesKeyFormats() {
        assertFalse(SupabaseFileStorageAdapter.isLegacyJwtKey("sb_secret_demo_key"));
        assertTrue(SupabaseFileStorageAdapter.isLegacyJwtKey("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.demo"));
        assertFalse(SupabaseFileStorageAdapter.isLegacyJwtKey(null));
    }
}
