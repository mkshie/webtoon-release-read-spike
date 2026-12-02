package io.github.mkshie.readspike.episode.dto;

import java.util.List;

/**
 * 회차 열람 응답. GET /api/episodes/{episodeId}/viewer
 *
 * @param charge 미리보기(유료) 회차인지
 * @param images 컷 이미지 목록. 컷 순서(seq)대로 정렬되어 있다
 */
public record ViewerResponse(
        Long episodeId,
        Long webtoonId,
        String webtoonTitle,
        int volumeNo,
        String title,
        boolean charge,
        List<Image> images
) {

    /**
     * 컷 이미지 한 장.
     *
     * @param seq       회차 안에서의 컷 순서(1부터)
     * @param imagePath 이미지 경로. 실험에서는 경로만 돌려주고 이미지 파일 전송은 다루지 않는다
     * @param width     너비(px). 화면이 이미지를 받기 전에 자리를 잡아 두는 데 쓴다
     * @param height    높이(px)
     */
    public record Image(int seq, String imagePath, int width, int height) {
    }
}
