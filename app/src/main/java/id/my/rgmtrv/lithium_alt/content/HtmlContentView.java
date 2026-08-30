package id.my.rgmtrv.lithium_alt.content;

import android.content.Context;
import android.widget.FrameLayout;
import id.my.rgmtrv.lithium_alt.annotations.AnnotationController;
import id.my.rgmtrv.lithium_alt.annotations.AnnotationRenderer;
import id.my.rgmtrv.lithium_alt.annotations.HtmlAnnotationRenderer;
import id.my.rgmtrv.lithium_alt.book.EPubBook;
import id.my.rgmtrv.lithium_alt.book.Rendition;
import id.my.rgmtrv.lithium_alt.fonts.Font;
import id.my.rgmtrv.lithium_alt.themes.Theme;

public class HtmlContentView extends ContentView {
    private HtmlContentWebView mContentWebView;

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public boolean canOverScroll() {
        return true;
    }

    public HtmlContentView(Context context, EPubBook ePubBook, ContentView.ContentClient contentClient) {
        super(context, ePubBook, contentClient);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public int getSupportedFeatures() {
        return this.mContentWebView.getSupportedFeatures();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void init() {
        HtmlContentWebView htmlContentWebView = new HtmlContentWebView(this.mContext, this.mContentClient, this.mBook);
        this.mContentWebView = htmlContentWebView;
        htmlContentWebView.clearCache(false);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -1);
        layoutParams.gravity = 17;
        addView(this.mContentWebView, layoutParams);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void release() {
        this.mContentWebView.destroy();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void loadUrl(String str) {
        this.mContentWebView.loadUrl(str);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setPage(int i, boolean z) {
        this.mContentWebView.setPage(i, z);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public int getPage() {
        return this.mContentWebView.getPage();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public int getPageCount() {
        return this.mContentWebView.getPageCount();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public int getPaperPage() {
        return this.mContentWebView.getPaperPage();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setReadingProgress(float f, boolean z) {
        this.mContentWebView.setReadingProgress(f, z);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public float getReadingProgress() {
        return this.mContentWebView.getReadingProgress();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void hideShowcasedPicture() {
        this.mContentWebView.hideShowcasedImage();
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void restoreShowcasedPicture(BookView.PictureRestoreCallback pictureRestoreCallback) {
        this.mContentWebView.restoreShowcasedImage(pictureRestoreCallback);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setTextSize(int i) {
        this.mContentWebView.setTextSize(i);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setMargin(int i) {
        this.mContentWebView.setMargin(i);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setFont(Font font) {
        this.mContentWebView.setFont(font);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setTheme(Theme theme) {
        this.mContentWebView.setTheme(theme);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setLineHeight(float f) {
        this.mContentWebView.setLineSpacing(f);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setTextAlign(int i) {
        this.mContentWebView.setTextAlign(i);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void setRendition(Rendition rendition) {
        this.mContentWebView.setRendition(rendition);
    }

    @Override // android.view.View
    public boolean canScrollHorizontally(int i) {
        return this.mContentWebView.canScrollHorizontally(i);
    }

    @Override // android.view.View
    public boolean canScrollVertically(int i) {
        return this.mContentWebView.canScrollVertically(i);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public boolean isPositionInView(float f) {
        return this.mContentWebView.isPositionInView(f);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void jumpToAnnotation(long j) {
        this.mContentWebView.jumpToAnnotation(j);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public void jumpToSearchResult(int i, int i2) {
        this.mContentWebView.jumpToSearchResult(i, i2);
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public String getTitle() {
        String title = this.mContentWebView.getTitle();
        if (title == null || "about:blank".equals(title)) {
            return null;
        }
        return title;
    }

    @Override // id.my.rgmtrv.lithium_alt.content.ContentView
    public AnnotationRenderer createAnnotationRenderer(AnnotationController annotationController) {
        return new HtmlAnnotationRenderer(annotationController, this.mContentWebView);
    }
}
