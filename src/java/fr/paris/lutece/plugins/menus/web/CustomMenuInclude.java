/*
 * Copyright (c) 2002-2025, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.menus.web;

import fr.paris.lutece.plugins.menus.business.CustomMenu;
import fr.paris.lutece.plugins.menus.business.CustomMenuHome;
import fr.paris.lutece.plugins.menus.business.CustomMenuItem;
import fr.paris.lutece.plugins.menus.business.CustomMenuItemHome;
import fr.paris.lutece.plugins.menus.service.CustomMenuService;
import fr.paris.lutece.plugins.menus.service.MenusService;
import fr.paris.lutece.portal.business.page.Page;
import fr.paris.lutece.portal.business.page.PageHome;
import fr.paris.lutece.portal.service.content.PageData;
import fr.paris.lutece.portal.service.includes.PageInclude;
import fr.paris.lutece.portal.service.security.SecurityService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import fr.paris.lutece.portal.service.template.HtmlMarkup;
import fr.paris.lutece.portal.web.constants.Parameters;
import fr.paris.lutece.util.html.HtmlTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.enterprise.inject.spi.CDI;
import jakarta.servlet.http.HttpServletRequest;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import fr.paris.lutece.portal.service.util.RepeatedErrorLog;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * MainTreeMenuInclude
 */
public class CustomMenuInclude implements PageInclude
{
	private static final Logger LOGGER = LogManager.getLogger( );
	private static final RepeatedErrorLog SUB_MENU_ERRORS = new RepeatedErrorLog( LOGGER );
	private static final String KEY_SUB_MENU = "submenu";
	// ///////////////////////////////////////////////////////////////////////////////////////////
	// Constants

	// Templates
	private static final String TEMPLATE_CUSTOM_MENU = "skin/plugins/menus/template_custom_menu.html";
	private static final String TEMPLATE_MAIN_MENU = "skin/plugins/menus/template_main_menu.html";
	private static final String TEMPLATE_SIDEBAR_MENU = "skin/plugins/menus/template_sidebar_menu.html";

	// Parameters
	private static final String PARAMETER_CURRENT_PAGE_ID = "current_page_id";
	private static final String PARAMETER_CURRENT_MENU = "customMenu";
	private static final String PARAMETER_CUSTOM_MAIN_MENU = "customMenuMainPage";
	private static final String PARAMETER_CUSTOM_INTERNAL_MENU = "customMenuInternalPage";
	private static final String PARAMETER_CUSTOM_SIDEBAR_MENU = "customMenuSideBar";
	private static final String PARAMETER_PAGE_MAIN_MENU = "page_main_menu_html"; // Old freemarker bookmark, used for
																					// retrocompatibility with anterior
																					// page_frameset version

	private static final String TYPE_MENU = "menu";
	private static final String TYPE_PAGE = "page";
	private static final String TYPE_MAIN_MENU = "main";
	private static final String TYPE_INTERNAL_MENU = "internal";
	private static final String TYPE_SIDEBAR_MENU = "sidebar";

	private static final Integer CURRENT_DEPTH = 1;
	private static final Integer MAX_DEPTH = 2;

	private MenusService _menusService = CDI.current( ).select( MenusService.class ).get( );

	/**
	 * Substitue specific Freemarker markers in the page template.
	 * 
	 * @param rootModel
	 *                  the HashMap containing markers to substitute
	 * @param data
	 *                  A PageData object containing applications data
	 * @param nMode
	 *                  The current mode
	 * @param request
	 *                  The HTTP request
	 */
	@Override
	public void fillTemplate( Map < String, Object > rootModel, PageData data, int nMode, HttpServletRequest request )
	{
		if( request != null )
		{
			int nCurrentPageId;

			/*
			 * test parameter name: page_id parameter for a PageContentService,
			 * current_page_id for a DocumentContentService
			 */
			String strParameterPageId = ( request.getParameter( PARAMETER_CURRENT_PAGE_ID ) == null )
					? Parameters.PAGE_ID
					: PARAMETER_CURRENT_PAGE_ID;

			try
			{
				nCurrentPageId = ( request.getParameter( strParameterPageId ) == null ) ? 0
						: Integer.parseInt( request.getParameter( strParameterPageId ) );
			}
			catch( NumberFormatException nfe )
			{
				LOGGER.debug( "The page id of the request is not a number, the root page is used" );
				nCurrentPageId = 0;
			}

			List < CustomMenu > listCostumMenu = CustomMenuHome.getCustomMenusList( );
			Boolean isInternalMenu = listCostumMenu.stream( )
					.anyMatch( menu -> Strings.CS.equals( menu.getType( ), TYPE_INTERNAL_MENU ) );

			for( CustomMenu cm : listCostumMenu )
			{
				if( ! StringUtils.isBlank( cm.getBookmark( ) ) )
				{
					loadMenuItems( cm, CURRENT_DEPTH, MAX_DEPTH, nMode, request );

					rootModel.put( cm.getBookmark( ),
							HtmlMarkup.of( getCustomMenuList( cm, nCurrentPageId, nMode, request, TYPE_MENU ) ) );

					if( Strings.CS.equals( cm.getType( ), TYPE_MAIN_MENU ) )
					{
						rootModel.put( PARAMETER_CUSTOM_MAIN_MENU,
								HtmlMarkup.of( getCustomMenuList( cm, nCurrentPageId, nMode, request, TYPE_MAIN_MENU ) ) );
						rootModel.put( PARAMETER_PAGE_MAIN_MENU,
								HtmlMarkup.of( getCustomMenuList( cm, nCurrentPageId, nMode, request, TYPE_MAIN_MENU ) ) ); // Compatibility
																											// with old
																											// page_frameset
																											// version
																											// (core <
																											// 7.0.1)

						// In case no internalMenu has been created, main menu is used by default in all
						// internal pages of the site.
						if( ! isInternalMenu )
						{
							rootModel.put( PARAMETER_CUSTOM_INTERNAL_MENU,
									HtmlMarkup.of( getCustomMenuList( cm, nCurrentPageId, nMode, request, TYPE_INTERNAL_MENU ) ) );
							rootModel.put( PARAMETER_PAGE_MAIN_MENU,
									HtmlMarkup.of( getCustomMenuList( cm, nCurrentPageId, nMode, request, TYPE_MAIN_MENU ) ) ); // Compatibility
																												// with
																												// old
																												// page_frameset
																												// version
																												// (core
																												// <
																												// 7.0.1)

						}
					}

					if( Strings.CS.equals( cm.getType( ), TYPE_INTERNAL_MENU ) )
					{
						rootModel.put( PARAMETER_CUSTOM_INTERNAL_MENU,
								HtmlMarkup.of( getCustomMenuList( cm, nCurrentPageId, nMode, request, TYPE_INTERNAL_MENU ) ) );
					}

					if( Strings.CS.equals( cm.getType( ), TYPE_SIDEBAR_MENU ) )
					{
						rootModel.put( PARAMETER_CUSTOM_SIDEBAR_MENU,
								HtmlMarkup.of( getCustomMenuList( cm, nCurrentPageId, nMode, request, TYPE_SIDEBAR_MENU ) ) );
					}
				}
			}
		}
	}

	/**
	 * Display the list of childpages pages for first level of childpages
	 * 
	 * @param nCurrentPageId
	 *                       The current page id
	 * @param nMode
	 *                       The current mode
	 * @param request
	 *                       The HTTP request
	 * @return the list of childpages
	 */
	private String getCustomMenuList( CustomMenu cm, int nCurrentPageId, int nMode, HttpServletRequest request,
			String strTypeMenu )
	{
		HashMap < String, Object > modelList = new HashMap < String, Object >( );
		Locale locale = null;
		if( request != null )
		{
			locale = request.getLocale( );
		}

		// Define the site path from url, by mode
		modelList.put( MenusService.MARKER_SITE_PATH, _menusService.getSitePath( nMode ) );
		modelList.put( PARAMETER_CURRENT_MENU, cm );

		String strTemplate = getTemplateByType( strTypeMenu );

		HtmlTemplate templateList = AppTemplateService.getTemplate( strTemplate, locale, modelList );

		return templateList.getHtml( );
	}

	private String getTemplateByType( String strTypeMenu )
	{
		switch( strTypeMenu )
		{
			case TYPE_MAIN_MENU :
				return TEMPLATE_MAIN_MENU;
			case TYPE_INTERNAL_MENU :
				return TEMPLATE_MAIN_MENU;
			case TYPE_SIDEBAR_MENU :
				return TEMPLATE_SIDEBAR_MENU;
			default :
				return TEMPLATE_CUSTOM_MENU;
		}
	}

	/**
	 * Loads menu items recursively, setting sub-menus for menu type items
	 * 
	 * @param menu The menu to load items for
	 * @param nMode The current mode: in the front office the « page » items the visitor may not see are left out
	 * @param request The HTTP request
	 */
	private void loadMenuItems( CustomMenu menu, Integer currentDepth, Integer maxDepth, int nMode, HttpServletRequest request )
	{
		// Stop recursion if maximum depth is exceeded
		if( currentDepth > maxDepth )
		{
			return;
		}

		List < CustomMenuItem > listItems = CustomMenuItemHome.getCustomMenuItemsListByMenuId( menu.getId( ) );

		if( nMode != CustomMenuService.MODE_ADMIN && SecurityService.isAuthenticationEnable( ) )
		{
			listItems.removeIf( item -> ! isPageItemVisible( item, request ) );
		}

		for( CustomMenuItem item : listItems )
		{
			if( Strings.CS.equals( item.getType( ), TYPE_MENU ) && ! StringUtils.isBlank( item.getSourceItemId( ) ) )
			{
				try
				{
					Integer nId = Integer.parseInt( item.getSourceItemId( ) );
					CustomMenu subMenu = CustomMenuHome.findByPrimaryKey( nId );

					// Recursive call to load sub-menu items
					if( subMenu != null )
					{
						// Load items for submenu
						List < CustomMenuItem > items = CustomMenuItemHome.getCustomMenuItemsListByMenuId( nId );
						subMenu.setListItems( items );

						loadMenuItems( subMenu, currentDepth + 1, maxDepth, nMode, request );
						item.setSubMenu( subMenu );
					}
				}
				catch( Exception e )
				{
					// once, then counted: a menu is loaded at each page
					SUB_MENU_ERRORS.error( KEY_SUB_MENU, "The sub-menu " + item.getSourceItemId( ) + " of a custom menu cannot be loaded", e );
				}
			}
		}
		menu.setListItems( listItems );
	}

	/**
	 * Checks whether the visitor may see the page of a « page » item, with the rule of the core menus
	 * ({@link Page#isVisible})
	 * 
	 * @param item
	 *                the item
	 * @param request
	 *                the HTTP request
	 * @return false for a « page » item whose page is restricted to a role the visitor does not have, true otherwise
	 */
	private static boolean isPageItemVisible( CustomMenuItem item, HttpServletRequest request )
	{
		if( ! Strings.CS.equals( item.getType( ), TYPE_PAGE ) || ! StringUtils.isNumeric( item.getSourceItemId( ) ) )
		{
			return true;
		}

		Page page = PageHome.getPageWithoutImageContent( Integer.parseInt( item.getSourceItemId( ) ) );

		return ( page == null ) || page.isVisible( request );
	}
}
